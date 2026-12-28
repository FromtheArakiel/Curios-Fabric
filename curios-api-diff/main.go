package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"strings"
	"time"

	"github.com/fatih/color"
	"github.com/spf13/cobra"
)

type options struct {
	source          string
	jar             string
	decompiler      string
	java            string
	localPackage    string
	upstreamPackage string
	jsonOutput      bool
	showSame        bool
	keepTemp        bool
	mappings        bool
	profile         string
	colorMode       string
	timeout         time.Duration
}

type report struct {
	Source           string           `json:"source"`
	Jar              string           `json:"jar"`
	Decompiler       string           `json:"decompiler"`
	Profile          string           `json:"profile"`
	LocalTypes       int              `json:"localTypes"`
	UpstreamTypes    int              `json:"upstreamTypes"`
	MissingTypes     []string         `json:"missingTypes"`
	ExtraTypes       []string         `json:"extraTypes"`
	ChangedTypes     []typeChange     `json:"changedTypes"`
	PlatformChanges  []platformChange `json:"platformChanges"`
	IdenticalTypes   []string         `json:"identicalTypes"`
	MissingMembers   int              `json:"missingMembers"`
	ExtraMembers     int              `json:"extraMembers"`
	PlatformMappings int              `json:"platformMappings"`
}

type typeChange struct {
	Type           string   `json:"type"`
	HeaderLocal    string   `json:"headerLocal,omitempty"`
	HeaderUpstream string   `json:"headerUpstream,omitempty"`
	Missing        []string `json:"missing"`
	Extra          []string `json:"extra"`
}

var errDifferences = errors.New("API differences found")

func main() {
	cmd := newCommand()
	if err := cmd.Execute(); err != nil {
		if !errors.Is(err, errDifferences) {
			fmt.Fprintln(os.Stderr, "error:", err)
			os.Exit(2)
		}
		os.Exit(1)
	}
}

func newCommand() *cobra.Command {
	opts := &options{}
	cmd := &cobra.Command{
		Use:           "curios-api-diff --source <api-dir> --jar <curios.jar>",
		Short:         "Compare a local Curios API source tree with a NeoForge Curios jar",
		Version:       "1.1.0",
		SilenceUsage:  true,
		SilenceErrors: true,
		Args:          cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			return run(cmd.Context(), opts)
		},
	}
	flags := cmd.Flags()
	flags.StringVarP(&opts.source, "source", "s", "", "local API source directory")
	flags.StringVarP(&opts.jar, "jar", "j", "", "NeoForge Curios jar")
	flags.StringVarP(&opts.decompiler, "decompiler", "d", "", "Vineflower jar (required)")
	flags.StringVar(&opts.java, "java", "java", "Java executable")
	flags.StringVar(&opts.localPackage, "local-package", "dev.arakiel.curiosfabric.api", "local API package")
	flags.StringVar(&opts.upstreamPackage, "upstream-package", "top.theillusivec4.curios.api", "upstream API package")
	flags.BoolVar(&opts.jsonOutput, "json", false, "emit JSON")
	flags.BoolVar(&opts.showSame, "show-same", false, "include identical types")
	flags.BoolVar(&opts.keepTemp, "keep-temp", false, "keep decompiler output")
	flags.BoolVar(&opts.mappings, "mappings", false, "print the selected platform mapping table")
	flags.StringVar(&opts.profile, "profile", "auto", "platform profile: auto, 1.20.1, 1.21.1, or 26.x")
	flags.StringVar(&opts.colorMode, "color", "auto", "color output: auto, always, or never")
	flags.DurationVar(&opts.timeout, "timeout", 5*time.Minute, "decompiler timeout")
	return cmd
}

func run(parent context.Context, opts *options) error {
	if err := configureColor(opts.colorMode); err != nil {
		return err
	}
	if opts.mappings {
		resolvedProfile, err := resolveProfile(opts.profile, opts.source, opts.jar)
		if err != nil {
			return err
		}
		printMappings(resolvedProfile)
		return nil
	}
	if opts.source == "" {
		return errors.New("--source is required")
	}
	if opts.jar == "" {
		return errors.New("--jar is required")
	}
	if opts.decompiler == "" {
		return errors.New("--decompiler is required")
	}
	resolvedProfile, err := resolveProfile(opts.profile, opts.source, opts.jar)
	if err != nil {
		return err
	}

	source, err := findLocalAPIRoot(opts.source, opts.localPackage)
	if err != nil {
		return err
	}
	jar, err := filepath.Abs(opts.jar)
	if err != nil {
		return err
	}
	if stat, err := os.Stat(jar); err != nil || stat.IsDir() {
		return fmt.Errorf("invalid jar: %s", jar)
	}
	decompiler, err := filepath.Abs(opts.decompiler)
	if err != nil {
		return err
	}

	temp, err := os.MkdirTemp("", "curios-api-diff-*")
	if err != nil {
		return err
	}
	if opts.keepTemp {
		fmt.Fprintln(os.Stderr, "decompiler output:", temp)
	} else {
		defer os.RemoveAll(temp)
	}
	ctx, cancel := context.WithTimeout(parent, opts.timeout)
	defer cancel()
	if err := decompile(ctx, opts.java, decompiler, jar, temp); err != nil {
		return err
	}

	upstream, err := findUpstreamAPIRoot(temp, opts.upstreamPackage)
	if err != nil {
		return err
	}
	localIndex, err := parseSourceTree(source, opts.localPackage)
	if err != nil {
		return err
	}
	upstreamIndex, err := parseSourceTree(upstream, opts.upstreamPackage)
	if err != nil {
		return err
	}

	result := compareAPI(localIndex, upstreamIndex, resolvedProfile)
	result.Source = source
	result.Jar = jar
	result.Decompiler = decompiler
	result.Profile = resolvedProfile

	if opts.jsonOutput {
		encoder := json.NewEncoder(os.Stdout)
		encoder.SetIndent("", "  ")
		if err := encoder.Encode(result); err != nil {
			return err
		}
	} else {
		printReport(result, opts.showSame)
	}
	if hasDifferences(result) {
		return errDifferences
	}
	return nil
}

func configureColor(mode string) error {
	switch strings.ToLower(mode) {
	case "auto":
		return nil
	case "always":
		color.NoColor = false
		return nil
	case "never":
		color.NoColor = true
		return nil
	default:
		return fmt.Errorf("invalid --color %q: use auto, always, or never", mode)
	}
}

func resolveProfile(value, source, jar string) (string, error) {
	if value == "" || value == "auto" {
		detected := detectProfile(source, jar)
		if detected == "" {
			return "", errors.New("could not detect platform profile; pass --profile 1.20.1, 1.21.1, or 26.x")
		}
		return detected, nil
	}
	if value == "26" {
		value = profile26x
	}
	if !validProfile(value) {
		return "", fmt.Errorf("invalid --profile %q: use auto, 1.20.1, 1.21.1, or 26.x", value)
	}
	return value, nil
}

func findLocalAPIRoot(input, pkg string) (string, error) {
	root, err := filepath.Abs(input)
	if err != nil {
		return "", err
	}
	suffix := filepath.FromSlash(strings.ReplaceAll(pkg, ".", "/"))
	candidates := []string{
		root,
		filepath.Join(root, suffix),
		filepath.Join(root, "src", "main", "java", suffix),
	}
	for _, candidate := range candidates {
		if containsJavaFiles(candidate) {
			return candidate, nil
		}
	}
	return "", fmt.Errorf("could not find %s under %s", pkg, root)
}

func containsJavaFiles(root string) bool {
	stat, err := os.Stat(root)
	if err != nil || !stat.IsDir() {
		return false
	}
	found := false
	_ = filepath.WalkDir(root, func(path string, entry os.DirEntry, err error) error {
		if err == nil && !entry.IsDir() && strings.HasSuffix(entry.Name(), ".java") {
			found = true
			return filepath.SkipAll
		}
		return nil
	})
	return found
}

func decompile(ctx context.Context, java, decompiler, jar, output string) error {
	cmd := exec.CommandContext(ctx, java, "-jar", decompiler, jar, output)
	data, err := cmd.CombinedOutput()
	if ctx.Err() == context.DeadlineExceeded {
		return fmt.Errorf("decompiler timed out")
	}
	if err != nil {
		text := strings.TrimSpace(string(data))
		if len(text) > 4000 {
			text = text[len(text)-4000:]
		}
		return fmt.Errorf("Vineflower failed: %w\n%s", err, text)
	}
	return nil
}

func findUpstreamAPIRoot(temp, pkg string) (string, error) {
	root := filepath.Join(temp, filepath.FromSlash(strings.ReplaceAll(pkg, ".", "/")))
	if containsJavaFiles(root) {
		return root, nil
	}
	return "", fmt.Errorf("decompiler output does not contain %s", pkg)
}

func hasDifferences(result report) bool {
	return len(result.MissingTypes) > 0 || len(result.ExtraTypes) > 0 ||
		len(result.ChangedTypes) > 0 || result.MissingMembers > 0 || result.ExtraMembers > 0
}

func printReport(result report, showSame bool) {
	red := color.New(color.FgRed, color.Bold).SprintFunc()
	green := color.New(color.FgGreen).SprintFunc()
	greenBold := color.New(color.FgGreen, color.Bold).SprintFunc()

	fmt.Printf("local:    %s (%d types)\n", result.Source, result.LocalTypes)
	fmt.Printf("upstream: %s (%d types)\n", result.Jar, result.UpstreamTypes)
	fmt.Printf("profile:  %s\n\n", result.Profile)

	for _, name := range result.MissingTypes {
		fmt.Println(red("MISSING TYPE  " + name))
	}
	for _, name := range result.ExtraTypes {
		fmt.Println(red("EXTRA TYPE    " + name))
	}
	for _, change := range result.ChangedTypes {
		fmt.Println(red("TYPE " + change.Type))
		if change.HeaderLocal != change.HeaderUpstream &&
			(change.HeaderLocal != "" || change.HeaderUpstream != "") {
			fmt.Println(red("  - local:    " + change.HeaderLocal))
			fmt.Println(red("  + upstream: " + change.HeaderUpstream))
		}
		for _, member := range change.Missing {
			fmt.Println(red("  - missing:  " + member))
		}
		for _, member := range change.Extra {
			fmt.Println(red("  + extra:    " + member))
		}
	}
	for _, change := range result.PlatformChanges {
		fmt.Println(greenBold("PLATFORM " + change.Kind + "  " + change.Type))
		fmt.Println(green("  " + formatPlatformChange(change)))
	}
	if showSame {
		for _, name := range result.IdenticalTypes {
			fmt.Println(green("OK TYPE       " + name))
		}
	}
	if len(result.ChangedTypes) > 0 || len(result.PlatformChanges) > 0 {
		fmt.Println()
	}
	summary := fmt.Sprintf(
		"summary: %d missing types, %d extra types, %d changed types, %d missing members, %d extra members; %d platform mappings",
		len(result.MissingTypes), len(result.ExtraTypes), len(result.ChangedTypes),
		result.MissingMembers, result.ExtraMembers, result.PlatformMappings)
	if hasDifferences(result) {
		fmt.Println(red(summary))
	} else {
		fmt.Println(green(summary))
	}
}

func formatPlatformChange(change platformChange) string {
	upstream := change.Upstream
	if upstream == "" {
		upstream = "<none>"
	}
	local := change.Local
	if local == "" {
		local = "<none>"
	}
	return fmt.Sprintf("[%s] %s -> %s: %s", change.Category, upstream, local, change.Note)
}

func printMappings(profile string) {
	greenBold := color.New(color.FgGreen, color.Bold).SprintFunc()
	fmt.Println(greenBold("platform mappings for " + profile))
	for _, line := range mappingLines(profile) {
		fmt.Println(line)
	}
}

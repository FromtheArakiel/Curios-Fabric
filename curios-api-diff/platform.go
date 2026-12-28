package main

import (
	"fmt"
	"path/filepath"
	"sort"
	"strings"
)

const (
	profile1201 = "1.20.1"
	profile1211 = "1.21.1"
	profile26x  = "26.x"
)

var allProfiles = []string{profile1201, profile1211, profile26x}
var legacyProfiles = []string{profile1201, profile1211}

type platformRule struct {
	Profiles   []string
	Category   string
	Upstream   string
	Local      string
	Note       string
	HeaderOnly bool
	EraseArgs  bool
}

type typeMappingRule struct {
	Profiles      []string
	Category      string
	MissingPrefix string
	ExtraNames    []string
	Note          string
}

type memberAliasRule struct {
	Profiles []string
	Type     string
	Upstream string
	Local    string
	Category string
	Note     string
}

type inheritedRule struct {
	Profiles    []string
	Type        string
	LocalParent string
	Members     []string
	Category    string
	Note        string
}

type platformChange struct {
	Kind     string `json:"kind"`
	Type     string `json:"type"`
	Upstream string `json:"upstream"`
	Local    string `json:"local,omitempty"`
	Category string `json:"category"`
	Note     string `json:"note"`
}

type memberSurfaceRule struct {
	Profiles   []string
	Type       string
	TypePrefix string
	Members    []string
	Category   string
	Note       string
}

var platformRules = []platformRule{
	{
		Profiles: allProfiles,
		Category: "capability",
		Upstream: "EntityCapability",
		Local:    "CapabilityKey",
		Note:     "NeoForge capability descriptors are represented by Gemini CapabilityKey values.",
	},
	{
		Profiles: allProfiles,
		Category: "capability",
		Upstream: "ItemCapability",
		Local:    "CapabilityKey",
		Note:     "NeoForge item capability descriptors are represented by Gemini CapabilityKey values.",
	},
	{
		Profiles: legacyProfiles,
		Category: "capability",
		Upstream: "Capability",
		Local:    "CapabilityKey",
		Note:     "Legacy Forge/NeoForge capability values are represented by Gemini CapabilityKey values.",
	},
	{
		Profiles:  []string{profile26x},
		Category:  "transfer",
		Upstream:  "ResourceHandler",
		Local:     "IItemHandlerModifiable",
		Note:      "NeoForge Transfer resource handlers map to Curios Fabric item handlers.",
		EraseArgs: true,
	},
	{
		Profiles: []string{profile26x},
		Category: "transfer",
		Upstream: "ItemResource",
		Local:    "ItemStack",
		Note:     "NeoForge ItemResource values map to ItemStack on Fabric.",
	},
	{
		Profiles:   []string{profile26x},
		Category:   "handler",
		Upstream:   "ItemStacksResourceHandler",
		Local:      "ItemStackHandler",
		Note:       "NeoForge's stack resource base maps to the loader-neutral ItemStackHandler.",
		HeaderOnly: true,
	},
	{
		Profiles: allProfiles,
		Category: "condition",
		Upstream: "ICondition",
		Local:    "ResourceCondition",
		Note:     "NeoForge/Forge resource conditions map to Fabric resource conditions.",
	},
	{
		Profiles: allProfiles,
		Category: "item-access",
		Upstream: "ItemAccess",
		Note:     "NeoForge ItemAccess has no Fabric transfer-access equivalent.",
	},
	{
		Profiles:   allProfiles,
		Category:   "serialization",
		Upstream:   "ValueIOSerializable",
		Note:       "NeoForge ValueIO serialization is represented by Gemini components.",
		HeaderOnly: true,
		EraseArgs:  true,
	},
	{
		Profiles:   allProfiles,
		Category:   "event",
		Upstream:   "LivingEvent",
		Local:      "ICuriosEvent",
		Note:       "NeoForge living events map to the Curios event bus contract.",
		HeaderOnly: true,
	},
	{
		Profiles:   allProfiles,
		Category:   "event",
		Upstream:   "Event",
		Local:      "ICuriosEvent",
		Note:       "NeoForge events map to the Curios event bus contract.",
		HeaderOnly: true,
	},
	{
		Profiles:   allProfiles,
		Category:   "event",
		Upstream:   "IModBusEvent",
		Local:      "ICuriosEvent",
		Note:       "Mod-bus event markers map to the Curios event bus contract.",
		HeaderOnly: true,
	},
	{
		Profiles:   allProfiles,
		Category:   "event",
		Upstream:   "ICancellableEvent",
		Local:      "ICancellableCuriosEvent",
		Note:       "NeoForge cancellable events map to the cancellable Curios event contract.",
		HeaderOnly: true,
	},
}

var typeMappingRules = []typeMappingRule{
	{
		Profiles:      allProfiles,
		Category:      "internal-service",
		MissingPrefix: "internal.",
		Note:          "NeoForge ServiceLoader internals are replaced by direct Fabric runtime services.",
	},
	{
		Profiles: allProfiles,
		Category: "event-bus",
		ExtraNames: []string{
			"event.CuriosEventBus",
			"event.ICuriosEvent",
			"event.ICancellableCuriosEvent",
		},
		Note: "Fabric uses an explicit Curios event bus instead of NeoForge/Forge event base classes.",
	},
	{
		Profiles: allProfiles,
		Category: "transfer-facade",
		ExtraNames: []string{
			"type.inventory.IItemHandler",
			"type.inventory.IItemHandlerModifiable",
		},
		Note: "These interfaces are the loader-neutral transfer facade used on Fabric.",
	},
}

var memberAliasRules = []memberAliasRule{
	{
		Profiles: allProfiles,
		Type:     "common.inventory.CuriosResourceHandler",
		Upstream: "getCapacity",
		Local:    "getStackLimit",
		Category: "transfer",
		Note:     "ItemResource capacity maps to ItemStack slot limits.",
	},
	{
		Profiles: allProfiles,
		Type:     "common.inventory.CuriosResourceHandler",
		Upstream: "isValid",
		Local:    "isItemValid",
		Category: "transfer",
		Note:     "ItemResource validation maps to ItemStack validation.",
	},
}

var inheritedRules = []inheritedRule{
	{
		Profiles:    allProfiles,
		Type:        "type.inventory.IDynamicStackHandler",
		LocalParent: "IItemHandlerModifiable",
		Members:     []string{"isItemValid", "getSlotLimit", "insertItem", "extractItem"},
		Category:    "transfer",
		Note:        "The ItemStack-shaped legacy methods are inherited from the Fabric handler facade.",
	},
}

var memberSurfaceRules = []memberSurfaceRule{
	{
		Profiles: allProfiles,
		Type:     "CuriosCapability",
		Members:  []string{"getItem", "getInventory", "getItemHandler", "register"},
		Category: "capability",
		Note:     "Fabric exposes Gemini lookup and explicit registration helpers in place of NeoForge capability wiring.",
	},
	{
		Profiles:   allProfiles,
		TypePrefix: "event.",
		Members:    []string{"getEntity", "isCanceled", "setCanceled"},
		Category:   "event",
		Note:       "Fabric event classes expose the context and cancellation methods supplied by NeoForge event base types.",
	},
}

func detectProfile(source, jar string) string {
	if profile := profileFromText(filepath.Base(jar)); profile != "" {
		return profile
	}
	parts := strings.Split(filepath.Clean(source), string(filepath.Separator))
	for i := len(parts) - 1; i >= 0; i-- {
		if profile := profileFromText(parts[i]); profile != "" {
			return profile
		}
	}
	return ""
}

func profileFromText(value string) string {
	value = strings.ToLower(value)
	switch {
	case strings.Contains(value, "1.20.1"):
		return profile1201
	case strings.Contains(value, "1.21.1"):
		return profile1211
	case strings.Contains(value, "26."):
		return profile26x
	default:
		return ""
	}
}

func validProfile(value string) bool {
	for _, profile := range allProfiles {
		if value == profile {
			return true
		}
	}
	return false
}

func profileMatches(profiles []string, profile string) bool {
	for _, candidate := range profiles {
		if candidate == profile {
			return true
		}
	}
	return false
}

func explainType(profile, typeName string, missing bool) (string, string, bool) {
	for _, rule := range typeMappingRules {
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		if missing && rule.MissingPrefix != "" && strings.HasPrefix(typeName, rule.MissingPrefix) {
			return rule.Category, rule.Note, true
		}
		if !missing {
			for _, name := range rule.ExtraNames {
				if name == typeName {
					return rule.Category, rule.Note, true
				}
			}
		}
	}
	return "", "", false
}

func platformHeaderEquivalent(upstream, local, profile string) bool {
	upPrefix, upBases := headerBases(upstream)
	localPrefix, localBases := headerBases(local)
	if normalizeSignature(upPrefix) != normalizeSignature(localPrefix) {
		return false
	}
	upCanonical := canonicalBases(upBases, profile, true)
	localCanonical := canonicalBases(localBases, profile, false)
	if len(upCanonical) != len(localCanonical) {
		return false
	}
	for i := range upCanonical {
		if upCanonical[i] != localCanonical[i] {
			return false
		}
	}
	return true
}

func headerBases(header string) (string, []string) {
	tokens := lexJava(header)
	keyword := -1
	for i, token := range tokens {
		if token == "class" || token == "interface" || token == "enum" || token == "record" ||
			token == "@" && i+1 < len(tokens) && tokens[i+1] == "interface" {
			keyword = i
			break
		}
	}
	if keyword < 0 {
		return header, nil
	}
	start := keyword + 1
	if start < len(tokens) && tokens[start] != "extends" && tokens[start] != "implements" {
		start++
	}
	for start < len(tokens) && tokens[start] != "extends" && tokens[start] != "implements" {
		start++
	}
	if start >= len(tokens) {
		return header, nil
	}
	prefix := joinTokens(tokens[:start])
	rest := tokens[start:]
	var bases []string
	var current []string
	angle := 0
	flush := func() {
		if len(current) > 0 {
			bases = append(bases, strings.TrimSpace(joinTokens(current)))
			current = nil
		}
	}
	for _, token := range rest {
		if token == "<" {
			angle++
			current = append(current, token)
			continue
		}
		if token == ">" {
			if angle > 0 {
				angle--
			}
			current = append(current, token)
			continue
		}
		if angle == 0 && (token == "extends" || token == "implements") {
			flush()
			continue
		}
		if angle == 0 && token == "," {
			flush()
			continue
		}
		current = append(current, token)
	}
	flush()
	return prefix, bases
}

func canonicalBases(bases []string, profile string, upstream bool) []string {
	set := make(map[string]struct{})
	for _, base := range bases {
		tokens := lexJava(base)
		if len(tokens) == 0 {
			continue
		}
		canonical := joinTokens(tokens)
		for _, rule := range platformRules {
			if !profileMatches(rule.Profiles, profile) {
				continue
			}
			match := rule.Upstream
			if !upstream {
				match = rule.Local
			}
			if match == "" || tokens[0] != match {
				continue
			}
			if rule.Local == "" {
				canonical = ""
			} else {
				canonical = "#" + rule.Category
			}
			break
		}
		if canonical != "" {
			set[canonical] = struct{}{}
		}
	}
	out := make([]string, 0, len(set))
	for value := range set {
		out = append(out, value)
	}
	sort.Strings(out)
	return out
}

type memberView struct {
	Kind   string
	Name   string
	Params int
}

func parseMemberView(signature string) memberView {
	tokens := lexJava(signature)
	if len(tokens) == 0 {
		return memberView{}
	}
	view := memberView{Kind: tokens[0]}
	switch view.Kind {
	case "method", "ctor":
		open := -1
		for i, token := range tokens {
			if token == "(" {
				open = i
				break
			}
		}
		if open > 0 {
			view.Name = tokens[open-1]
			close := matchingToken(tokens, open, "(", ")")
			if close > open {
				view.Params = countParameters(tokens[open+1 : close])
			}
		}
	case "field":
		for i := len(tokens) - 1; i >= 0; i-- {
			if isIdentifier(tokens[i]) {
				view.Name = tokens[i]
				break
			}
		}
	}
	return view
}

func countParameters(tokens []string) int {
	if len(tokens) == 0 {
		return 0
	}
	count := 1
	angle, paren, bracket := 0, 0, 0
	for _, token := range tokens {
		switch token {
		case "<":
			angle++
		case ">":
			if angle > 0 {
				angle--
			}
		case "(":
			paren++
		case ")":
			if paren > 0 {
				paren--
			}
		case "[":
			bracket++
		case "]":
			if bracket > 0 {
				bracket--
			}
		case ",":
			if angle == 0 && paren == 0 && bracket == 0 {
				count++
			}
		}
	}
	return count
}

func matchPlatformMember(typeName, upstream, local, profile string) (*platformRule, *memberAliasRule) {
	up := parseMemberView(upstream)
	loc := parseMemberView(local)
	if up.Kind != loc.Kind || (up.Kind == "method" && up.Params != loc.Params) {
		return nil, nil
	}

	var alias *memberAliasRule
	if up.Name == loc.Name {
		// Names already match.
	} else {
		for i := range memberAliasRules {
			rule := &memberAliasRules[i]
			if profileMatches(rule.Profiles, profile) &&
				rule.Type == typeName && rule.Upstream == up.Name && rule.Local == loc.Name {
				alias = rule
				break
			}
		}
		if alias == nil {
			return nil, nil
		}
	}

	for i := range platformRules {
		rule := &platformRules[i]
		if rule.HeaderOnly || !profileMatches(rule.Profiles, profile) {
			continue
		}
		if !hasToken(upstream, rule.Upstream) {
			continue
		}
		if rule.Local == "" || hasToken(local, rule.Local) {
			return rule, alias
		}
	}
	return nil, alias
}

func platformUnsupportedMember(upstream, profile string) *platformRule {
	for i := range platformRules {
		rule := &platformRules[i]
		if rule.HeaderOnly || rule.Local != "" || !profileMatches(rule.Profiles, profile) {
			continue
		}
		if hasToken(upstream, rule.Upstream) {
			return rule
		}
	}
	return nil
}

func explainExtraMember(typeName, member, profile string) *memberSurfaceRule {
	view := parseMemberView(member)
	for i := range memberSurfaceRules {
		rule := &memberSurfaceRules[i]
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		if rule.Type != "" && rule.Type != typeName {
			continue
		}
		if rule.TypePrefix != "" && !strings.HasPrefix(typeName, rule.TypePrefix) {
			continue
		}
		for _, name := range rule.Members {
			if view.Name == name {
				return rule
			}
		}
	}
	return nil
}

func inheritedPlatformMember(typeName, memberName, localHeader, profile string) *inheritedRule {
	for i := range inheritedRules {
		rule := &inheritedRules[i]
		if !profileMatches(rule.Profiles, profile) || rule.Type != typeName ||
			!hasToken(localHeader, rule.LocalParent) {
			continue
		}
		for _, member := range rule.Members {
			if member == memberName {
				return rule
			}
		}
	}
	return nil
}

func hasToken(signature, target string) bool {
	for _, token := range lexJava(signature) {
		if token == target {
			return true
		}
	}
	return false
}

func mappingLines(profile string) []string {
	var lines []string
	for _, rule := range platformRules {
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		lines = append(lines, fmt.Sprintf("%-13s %-22s %s -> %s  %s",
			rule.Category, strings.Join(rule.Profiles, ","), rule.Upstream,
			emptyAsNone(rule.Local), rule.Note))
	}
	for _, rule := range memberAliasRules {
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		lines = append(lines, fmt.Sprintf("%-13s %-22s %s.%s -> %s  %s",
			rule.Category, strings.Join(rule.Profiles, ","), rule.Type,
			rule.Upstream, rule.Local, rule.Note))
	}
	for _, rule := range inheritedRules {
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		lines = append(lines, fmt.Sprintf("%-13s %-22s %s -> parent %s  %s",
			rule.Category, strings.Join(rule.Profiles, ","), rule.Type,
			rule.LocalParent, rule.Note))
	}
	for _, rule := range typeMappingRules {
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		if rule.MissingPrefix != "" {
			lines = append(lines, fmt.Sprintf("%-13s %-22s upstream %s* -> omitted  %s",
				rule.Category, strings.Join(rule.Profiles, ","), rule.MissingPrefix, rule.Note))
		}
		if len(rule.ExtraNames) > 0 {
			lines = append(lines, fmt.Sprintf("%-13s %-22s local %s  %s",
				rule.Category, strings.Join(rule.Profiles, ","),
				strings.Join(rule.ExtraNames, ", "), rule.Note))
		}
	}
	for _, rule := range memberSurfaceRules {
		if !profileMatches(rule.Profiles, profile) {
			continue
		}
		scope := rule.Type
		if scope == "" {
			scope = rule.TypePrefix + "*"
		}
		lines = append(lines, fmt.Sprintf("%-13s %-22s %s %s  %s",
			rule.Category, strings.Join(rule.Profiles, ","), scope,
			strings.Join(rule.Members, ","), rule.Note))
	}
	sort.Strings(lines)
	return lines
}

func emptyAsNone(value string) string {
	if value == "" {
		return "<none>"
	}
	return value
}

package main

import (
	"fmt"
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strings"
	"unicode"
)

type apiIndex struct {
	Types map[string]*apiType
}

type apiType struct {
	Key     string
	Header  string
	Members map[string]struct{}
}

type sourceParser struct {
	localPackage    string
	upstreamPackage string
	types           map[string]*apiType
}

var packagePattern = regexp.MustCompile(`(?m)\bpackage\s+([A-Za-z_$][\w$]*(?:\.[A-Za-z_$][\w$]*)*)\s*;`)

func parseSourceTree(root, apiPackage string) (*apiIndex, error) {
	parser := &sourceParser{
		localPackage:    "dev.arakiel.curiosfabric.api",
		upstreamPackage: "top.theillusivec4.curios.api",
		types:           make(map[string]*apiType),
	}
	if apiPackage == "top.theillusivec4.curios.api" {
		parser.localPackage = apiPackage
	} else {
		parser.localPackage = apiPackage
	}

	err := filepath.WalkDir(root, func(path string, entry os.DirEntry, err error) error {
		if err != nil {
			return err
		}
		if entry.IsDir() || !strings.HasSuffix(entry.Name(), ".java") {
			return nil
		}
		if entry.Name() == "package-info.java" || entry.Name() == "module-info.java" {
			return nil
		}
		source, err := os.ReadFile(path)
		if err != nil {
			return err
		}
		if err := parser.parseFile(string(source), apiPackage); err != nil {
			return fmt.Errorf("%s: %w", path, err)
		}
		return nil
	})
	if err != nil {
		return nil, err
	}
	return &apiIndex{Types: parser.types}, nil
}

func (p *sourceParser) parseFile(source, apiPackage string) error {
	clean := sanitizeJava(source)
	match := packagePattern.FindStringSubmatch(clean)
	if len(match) != 2 {
		return fmt.Errorf("package declaration not found")
	}
	pkg := match[1]
	if pkg != apiPackage && !strings.HasPrefix(pkg, apiPackage+".") {
		return nil
	}
	packageKey := strings.TrimPrefix(strings.TrimPrefix(pkg, apiPackage), ".")
	p.scanTopLevel(clean, packageKey)
	return nil
}

func (p *sourceParser) scanTopLevel(clean, packageKey string) {
	start := 0
	parenDepth, bracketDepth, braceDepth := 0, 0, 0
	for i := 0; i < len(clean); i++ {
		switch clean[i] {
		case '(':
			parenDepth++
		case ')':
			if parenDepth > 0 {
				parenDepth--
			}
		case '[':
			bracketDepth++
		case ']':
			if bracketDepth > 0 {
				bracketDepth--
			}
		case '{':
			if parenDepth != 0 || bracketDepth != 0 || braceDepth != 0 {
				braceDepth++
				continue
			}
			header := strings.TrimSpace(clean[start:i])
			if kind, ok := typeHeader(header); ok {
				end := matchingBrace(clean, i)
				if end > i {
					p.parseType(header, clean[i+1:end], packageKey, "", kind)
					i = end
					start = end + 1
					continue
				}
			}
			braceDepth = 1
		case '}':
			if braceDepth > 0 {
				braceDepth--
			}
		case ';':
			if parenDepth == 0 && bracketDepth == 0 && braceDepth == 0 {
				start = i + 1
			}
		}
	}
}

func (p *sourceParser) parseType(header, body, packageKey, outerKey, kind string) {
	_, name, visibility, modifiers, suffix, ok := normalizeTypeHeader(header)
	if !ok || visibility == "private" {
		return
	}
	if visibility == "" && !strings.Contains(outerKey, "$interface") {
		if outerKey == "" {
			return
		}
	}
	if visibility == "" {
		return
	}

	key := name
	if packageKey != "" {
		key = packageKey + "." + name
	}
	if outerKey != "" {
		key = outerKey + "." + name
	}
	p.types[key] = &apiType{
		Key:     key,
		Header:  normalizeSignature(fmt.Sprintf("type %s %s %s %s", visibility, modifiers, kind, suffix)),
		Members: make(map[string]struct{}),
	}

	interfaceLike := kind == "interface" || kind == "@interface"
	body = p.extractEnumConstants(body, kind, name, key)
	p.scanMembers(body, key, name, interfaceLike)
	p.addImplicitConstructor(key, kind)
}

func (p *sourceParser) extractEnumConstants(body, kind, typeName, key string) string {
	if kind != "enum" {
		return body
	}
	stop := topLevelChar(body, ';')
	if stop < 0 {
		stop = len(body)
	}
	constants := body[:stop]
	for _, part := range splitTopLevel(constants, ',') {
		part = strings.TrimSpace(stripAnnotations(part))
		if part == "" {
			continue
		}
		if open := strings.IndexByte(part, '('); open >= 0 {
			part = strings.TrimSpace(part[:open])
		}
		if brace := strings.IndexByte(part, '{'); brace >= 0 {
			part = strings.TrimSpace(part[:brace])
		}
		fields := strings.Fields(part)
		if len(fields) == 0 {
			continue
		}
		name := fields[len(fields)-1]
		p.types[key].Members[normalizeSignature(
			"field public static final "+typeName+" "+name)] = struct{}{}
	}
	if stop < len(body) {
		return body[stop+1:]
	}
	return ""
}

func (p *sourceParser) scanMembers(body, key, typeName string, interfaceLike bool) {
	start := 0
	parenDepth, bracketDepth, braceDepth := 0, 0, 0
	for i := 0; i < len(body); i++ {
		switch body[i] {
		case '(':
			parenDepth++
		case ')':
			if parenDepth > 0 {
				parenDepth--
			}
		case '[':
			bracketDepth++
		case ']':
			if bracketDepth > 0 {
				bracketDepth--
			}
		case '{':
			if parenDepth != 0 || bracketDepth != 0 || braceDepth != 0 {
				braceDepth++
				continue
			}
			header := strings.TrimSpace(body[start:i])
			if kind, ok := typeHeader(header); ok {
				end := matchingBrace(body, i)
				if end > i {
					p.parseNestedType(header, body[i+1:end], key, kind, interfaceLike)
					i = end
					start = end + 1
					continue
				}
			}
			if topLevelChar(header, '=') >= 0 {
				end := matchingBrace(body, i)
				if end > i {
					i = end
				}
				continue
			}
			p.addDeclaration(header, key, typeName, interfaceLike)
			end := matchingBrace(body, i)
			if end > i {
				i = end
			}
			start = i + 1
		case '}':
			if braceDepth > 0 {
				braceDepth--
			}
		case ';':
			if parenDepth == 0 && bracketDepth == 0 && braceDepth == 0 {
				decl := strings.TrimSpace(body[start:i])
				p.addDeclaration(decl, key, typeName, interfaceLike)
				start = i + 1
			}
		}
	}
}

func (p *sourceParser) parseNestedType(header, body, outerKey, kind string, parentInterface bool) {
	normalized, name, visibility, modifiers, suffix, ok := normalizeTypeHeader(header)
	if !ok || visibility == "private" {
		return
	}
	if visibility == "" && parentInterface {
		visibility = "public"
	}
	if visibility == "" {
		return
	}
	key := outerKey + "." + name
	p.types[key] = &apiType{
		Key:     key,
		Header:  normalizeSignature(fmt.Sprintf("type %s %s %s %s", visibility, modifiers, kind, suffix)),
		Members: make(map[string]struct{}),
	}
	body = p.extractEnumConstants(body, kind, name, key)
	p.scanMembers(body, key, name, kind == "interface" || kind == "@interface")
	p.addImplicitConstructor(key, kind)
	_ = normalized
}

func (p *sourceParser) addImplicitConstructor(key, kind string) {
	if kind != "class" {
		return
	}
	for member := range p.types[key].Members {
		if strings.HasPrefix(member, "ctor ") {
			return
		}
	}
	p.types[key].Members["ctor public ( )"] = struct{}{}
}

func (p *sourceParser) addDeclaration(decl, key, typeName string, interfaceLike bool) {
	decl = strings.TrimSpace(stripAnnotations(decl))
	if decl == "" {
		return
	}
	if _, ok := typeHeader(decl); ok {
		return
	}
	tokens := lexJava(decl)
	if len(tokens) == 0 || contains(tokens, "private") {
		return
	}
	if interfaceLike && !contains(tokens, "protected") && !contains(tokens, "private") {
		tokens = append([]string{"public"}, tokens...)
	}

	eq := topLevelToken(tokens, "=")
	open := topLevelToken(tokens, "(")
	if eq >= 0 && (open < 0 || eq < open) {
		tokens = tokens[:eq]
		if len(tokens) < 2 || tokens[0] != "public" && tokens[0] != "protected" {
			return
		}
		p.types[key].Members[normalizeSignature("field "+joinTokens(tokens))] = struct{}{}
		return
	}

	if open >= 0 {
		signature, ok := methodSignature(tokens, open, typeName)
		if ok {
			p.types[key].Members[normalizeSignature(signature)] = struct{}{}
		}
		return
	}

	if len(tokens) < 2 || (len(tokens) == 1 && tokens[0] == "static") {
		return
	}
	if tokens[0] != "public" && tokens[0] != "protected" {
		return
	}
	p.types[key].Members[normalizeSignature("field "+joinTokens(tokens))] = struct{}{}
}

func methodSignature(tokens []string, open int, typeName string) (string, bool) {
	close := matchingToken(tokens, open, "(", ")")
	if close < 0 || open == 0 {
		return "", false
	}
	name := tokens[open-1]
	if !isIdentifier(name) {
		return "", false
	}
	prefix := tokens[:open-1]
	if len(prefix) == 0 {
		return "", false
	}
	if prefix[0] != "public" && prefix[0] != "protected" {
		return "", false
	}
	params := normalizeParameters(tokens[open+1 : close])
	suffix := ""
	if close+1 < len(tokens) {
		suffix = " " + joinTokens(tokens[close+1:])
	}
	if name == typeName {
		return fmt.Sprintf("ctor %s(%s)%s", joinTokens(prefix), params, suffix), true
	}
	return fmt.Sprintf("method %s %s(%s)%s", joinTokens(prefix), name, params, suffix), true
}

func normalizeParameters(tokens []string) string {
	if len(tokens) == 0 {
		return ""
	}
	parts := splitTokenGroups(tokens, ",")
	out := make([]string, 0, len(parts))
	for _, part := range parts {
		if len(part) == 0 {
			continue
		}
		filtered := make([]string, 0, len(part))
		for _, token := range part {
			if token == "final" {
				continue
			}
			filtered = append(filtered, token)
		}
		if len(filtered) >= 2 && isIdentifier(filtered[len(filtered)-1]) {
			filtered = filtered[:len(filtered)-1]
		}
		out = append(out, joinTokens(filtered))
	}
	return strings.Join(out, ", ")
}

func normalizeTypeHeader(header string) (string, string, string, string, string, bool) {
	header = strings.TrimSpace(stripAnnotations(header))
	tokens := lexJava(header)
	if len(tokens) == 0 {
		return "", "", "", "", "", false
	}
	kindIndex := -1
	kind := ""
	for i := 0; i < len(tokens); i++ {
		if tokens[i] == "@" && i+1 < len(tokens) && tokens[i+1] == "interface" {
			kindIndex, kind = i, "@interface"
			break
		}
		switch tokens[i] {
		case "class", "interface", "enum", "record":
			kindIndex, kind = i, tokens[i]
		}
		if kindIndex >= 0 {
			break
		}
	}
	if kindIndex < 0 || kindIndex+1 >= len(tokens) || !isIdentifier(tokens[kindIndex+1]) {
		return "", "", "", "", "", false
	}
	name := tokens[kindIndex+1]
	prefixTokens := tokens[:kindIndex]
	visibility := "public"
	for _, token := range prefixTokens {
		if token == "private" || token == "protected" {
			visibility = token
		}
	}
	hasVisibility := contains(prefixTokens, "public") || contains(prefixTokens, "protected") || contains(prefixTokens, "private")
	if !hasVisibility {
		visibility = ""
	}
	modifiers := make([]string, 0)
	for _, token := range prefixTokens {
		if token != "public" && token != "protected" && token != "private" {
			modifiers = append(modifiers, token)
		}
	}
	suffixTokens := tokens[kindIndex+2:]
	normalized := fmt.Sprintf("type %s %s %s", kind, name, joinTokens(suffixTokens))
	return normalized, name, visibility, joinTokens(modifiers), joinTokens(suffixTokens), true
}

func typeHeader(text string) (string, bool) {
	_, _, _, _, _, ok := normalizeTypeHeader(text)
	if !ok {
		return "", false
	}
	tokens := lexJava(stripAnnotations(text))
	for i, token := range tokens {
		if token == "@" && i+1 < len(tokens) && tokens[i+1] == "interface" {
			return "@interface", true
		}
		switch token {
		case "class", "interface", "enum", "record":
			return token, true
		}
	}
	return "", false
}

func compareAPI(local, upstream *apiIndex, profile string) report {
	result := report{
		Profile:       profile,
		LocalTypes:    len(local.Types),
		UpstreamTypes: len(upstream.Types),
	}
	keys := unionKeys(local.Types, upstream.Types)
	for _, key := range keys {
		l, lok := local.Types[key]
		u, uok := upstream.Types[key]
		if !lok {
			if category, note, ok := explainType(profile, key, true); ok {
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "type", Type: key, Upstream: key, Category: category, Note: note,
				})
				continue
			}
			result.MissingTypes = append(result.MissingTypes, key)
			continue
		}
		if !uok {
			if category, note, ok := explainType(profile, key, false); ok {
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "type", Type: key, Local: key, Category: category, Note: note,
				})
				continue
			}
			result.ExtraTypes = append(result.ExtraTypes, key)
			continue
		}
		change := typeChange{Type: key}
		if l.Header != u.Header {
			if platformHeaderEquivalent(u.Header, l.Header, profile) {
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "header", Type: key, Upstream: u.Header, Local: l.Header,
					Category: "loader-surface",
					Note:     "Loader-specific supertypes and marker interfaces map to the Fabric contract.",
				})
			} else {
				change.HeaderLocal = l.Header
				change.HeaderUpstream = u.Header
			}
		}
		missingMembers := sortedSetDifference(u.Members, l.Members)
		extraMembers := sortedSetDifference(l.Members, u.Members)
		consumedExtra := make(map[string]bool)
		for _, upstreamMember := range missingMembers {
			memberName := parseMemberView(upstreamMember).Name
			if inherited := inheritedPlatformMember(key, memberName, l.Header, profile); inherited != nil {
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "member", Type: key, Upstream: upstreamMember,
					Local:    "inherited from " + inherited.LocalParent,
					Category: inherited.Category, Note: inherited.Note,
				})
				continue
			}
			if localMember, rule, alias, ok := findMemberReplacement(
				key, upstreamMember, extraMembers, consumedExtra, profile,
			); ok {
				consumedExtra[localMember] = true
				category, note := platformMappingDescription(rule, alias)
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "member", Type: key, Upstream: upstreamMember, Local: localMember,
					Category: category, Note: note,
				})
				continue
			}
			if rule := platformUnsupportedMember(upstreamMember, profile); rule != nil {
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "member", Type: key, Upstream: upstreamMember,
					Category: rule.Category, Note: rule.Note,
				})
				continue
			}
			change.Missing = append(change.Missing, upstreamMember)
		}
		for _, localMember := range extraMembers {
			if consumedExtra[localMember] {
				continue
			}
			if surface := explainExtraMember(key, localMember, profile); surface != nil {
				result.PlatformChanges = append(result.PlatformChanges, platformChange{
					Kind: "member", Type: key, Local: localMember,
					Category: surface.Category, Note: surface.Note,
				})
				continue
			}
			change.Extra = append(change.Extra, localMember)
		}
		result.MissingMembers += len(change.Missing)
		result.ExtraMembers += len(change.Extra)
		if change.HeaderLocal != change.HeaderUpstream ||
			len(change.Missing) > 0 || len(change.Extra) > 0 {
			result.ChangedTypes = append(result.ChangedTypes, change)
		} else {
			result.IdenticalTypes = append(result.IdenticalTypes, key)
		}
	}
	sort.Slice(result.PlatformChanges, func(i, j int) bool {
		left, right := result.PlatformChanges[i], result.PlatformChanges[j]
		if left.Type != right.Type {
			return left.Type < right.Type
		}
		if left.Kind != right.Kind {
			return left.Kind < right.Kind
		}
		if left.Upstream != right.Upstream {
			return left.Upstream < right.Upstream
		}
		return left.Local < right.Local
	})
	result.PlatformMappings = len(result.PlatformChanges)
	return result
}

func sortedSetDifference(left, right map[string]struct{}) []string {
	result := make([]string, 0)
	for value := range left {
		if _, ok := right[value]; !ok {
			result = append(result, value)
		}
	}
	sort.Strings(result)
	return result
}

func findMemberReplacement(
	typeName, upstream string,
	extras []string,
	consumed map[string]bool,
	profile string,
) (string, *platformRule, *memberAliasRule, bool) {
	upstreamView := parseMemberView(upstream)
	fallback := ""
	var fallbackRule *platformRule
	var fallbackAlias *memberAliasRule
	for _, local := range extras {
		if consumed[local] {
			continue
		}
		rule, alias := matchPlatformMember(typeName, upstream, local, profile)
		if rule == nil && alias == nil {
			continue
		}
		localView := parseMemberView(local)
		if upstreamView.Kind == localView.Kind && upstreamView.Name == localView.Name {
			return local, rule, alias, true
		}
		if fallback == "" {
			fallback, fallbackRule, fallbackAlias = local, rule, alias
		}
	}
	if fallback != "" {
		return fallback, fallbackRule, fallbackAlias, true
	}
	return "", nil, nil, false
}

func platformMappingDescription(rule *platformRule, alias *memberAliasRule) (string, string) {
	switch {
	case rule != nil && alias != nil:
		return alias.Category, alias.Note + " " + rule.Note
	case alias != nil:
		return alias.Category, alias.Note
	case rule != nil:
		return rule.Category, rule.Note
	default:
		return "platform", "Loader-specific member mapping."
	}
}

func unionKeys(a, b map[string]*apiType) []string {
	set := make(map[string]struct{}, len(a)+len(b))
	for key := range a {
		set[key] = struct{}{}
	}
	for key := range b {
		set[key] = struct{}{}
	}
	keys := make([]string, 0, len(set))
	for key := range set {
		keys = append(keys, key)
	}
	sort.Strings(keys)
	return keys
}

func sanitizeJava(source string) string {
	var out strings.Builder
	out.Grow(len(source))
	for i := 0; i < len(source); {
		if i+1 < len(source) && source[i] == '/' && source[i+1] == '/' {
			i += 2
			for i < len(source) && source[i] != '\n' {
				i++
			}
			continue
		}
		if i+1 < len(source) && source[i] == '/' && source[i+1] == '*' {
			i += 2
			for i+1 < len(source) && !(source[i] == '*' && source[i+1] == '/') {
				if source[i] == '\n' {
					out.WriteByte('\n')
				}
				i++
			}
			if i+1 < len(source) {
				i += 2
			}
			continue
		}
		if source[i] == '"' || source[i] == '\'' {
			quote := source[i]
			out.WriteByte(quote)
			i++
			for i < len(source) {
				if source[i] == '\\' && i+1 < len(source) {
					i += 2
					continue
				}
				if source[i] == quote {
					out.WriteByte(quote)
					i++
					break
				}
				i++
			}
			continue
		}
		out.WriteByte(source[i])
		i++
	}
	return out.String()
}

func stripAnnotations(text string) string {
	var out strings.Builder
	for i := 0; i < len(text); {
		if text[i] != '@' {
			out.WriteByte(text[i])
			i++
			continue
		}
		j := i + 1
		for j < len(text) && (isIdentPart(text[j]) || text[j] == '.') {
			j++
		}
		if strings.TrimSpace(text[i+1:j]) == "interface" {
			out.WriteString("@interface")
			i = j
			continue
		}
		for j < len(text) && unicode.IsSpace(rune(text[j])) {
			j++
		}
		if j < len(text) && text[j] == '(' {
			end := matchingChar(text, j, '(', ')')
			if end > j {
				j = end + 1
			}
		}
		out.WriteByte(' ')
		i = j
	}
	return out.String()
}

func lexJava(text string) []string {
	tokens := make([]string, 0)
	for i := 0; i < len(text); {
		r := rune(text[i])
		if unicode.IsSpace(r) {
			i++
			continue
		}
		if isIdentStart(text[i]) {
			start := i
			i++
			for i < len(text) && isIdentPart(text[i]) {
				i++
			}
			tokens = append(tokens, text[start:i])
			continue
		}
		if i+2 < len(text) && text[i:i+3] == "..." {
			tokens = append(tokens, "...")
			i += 3
			continue
		}
		if i+1 < len(text) {
			pair := text[i : i+2]
			switch pair {
			case "->", "::", "==", "!=", "<=", ">=", "&&", "||", "++", "--":
				tokens = append(tokens, pair)
				i += 2
				continue
			}
		}
		tokens = append(tokens, string(text[i]))
		i++
	}
	return tokens
}

func joinTokens(tokens []string) string {
	return strings.Join(tokens, " ")
}

func normalizeSignature(signature string) string {
	tokens := lexJava(signature)
	tokens = collapseQualifiedTypes(tokens)
	text := joinTokens(tokens)
	replacements := []string{
		"dev . arakiel . curiosfabric . api",
		"top . theillusivec4 . curios . api",
	}
	for _, prefix := range replacements {
		text = strings.ReplaceAll(text, prefix, "api")
	}
	return text
}

func collapseQualifiedTypes(tokens []string) []string {
	out := make([]string, 0, len(tokens))
	for i := 0; i < len(tokens); {
		if !isIdentifier(tokens[i]) {
			out = append(out, tokens[i])
			i++
			continue
		}
		end := i
		for end+2 < len(tokens) && tokens[end+1] == "." && isIdentifier(tokens[end+2]) {
			end += 2
		}
		out = append(out, tokens[end])
		i = end + 1
	}
	return out
}

func topLevelChar(text string, target byte) int {
	paren, bracket, brace, angle := 0, 0, 0, 0
	for i := 0; i < len(text); i++ {
		switch text[i] {
		case '(':
			paren++
		case ')':
			if paren > 0 {
				paren--
			}
		case '[':
			bracket++
		case ']':
			if bracket > 0 {
				bracket--
			}
		case '{':
			brace++
		case '}':
			if brace > 0 {
				brace--
			}
		case '<':
			angle++
		case '>':
			if angle > 0 {
				angle--
			}
		default:
			if text[i] == target && paren == 0 && bracket == 0 && brace == 0 && angle == 0 {
				return i
			}
		}
		if text[i] == target && paren == 0 && bracket == 0 && brace == 0 && angle == 0 {
			return i
		}
	}
	return -1
}

func splitTopLevel(text string, delimiter byte) []string {
	var parts []string
	start := 0
	paren, bracket, brace, angle := 0, 0, 0, 0
	for i := 0; i < len(text); i++ {
		switch text[i] {
		case '(':
			paren++
		case ')':
			if paren > 0 {
				paren--
			}
		case '[':
			bracket++
		case ']':
			if bracket > 0 {
				bracket--
			}
		case '{':
			brace++
		case '}':
			if brace > 0 {
				brace--
			}
		case '<':
			angle++
		case '>':
			if angle > 0 {
				angle--
			}
		default:
			if text[i] == delimiter && paren == 0 && bracket == 0 && brace == 0 && angle == 0 {
				parts = append(parts, text[start:i])
				start = i + 1
			}
		}
	}
	parts = append(parts, text[start:])
	return parts
}

func splitTokenGroups(tokens []string, delimiter string) [][]string {
	var groups [][]string
	start := 0
	paren, bracket, brace, angle := 0, 0, 0, 0
	for i, token := range tokens {
		switch token {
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
		case "{":
			brace++
		case "}":
			if brace > 0 {
				brace--
			}
		case "<":
			angle++
		case ">":
			if angle > 0 {
				angle--
			}
		default:
			if token == delimiter && paren == 0 && bracket == 0 && brace == 0 && angle == 0 {
				groups = append(groups, tokens[start:i])
				start = i + 1
			}
		}
	}
	groups = append(groups, tokens[start:])
	return groups
}

func topLevelToken(tokens []string, target string) int {
	paren, bracket, brace, angle := 0, 0, 0, 0
	for i, token := range tokens {
		if token == target && paren == 0 && bracket == 0 && brace == 0 && angle == 0 {
			return i
		}
		switch token {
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
		case "{":
			brace++
		case "}":
			if brace > 0 {
				brace--
			}
		case "<":
			angle++
		case ">":
			if angle > 0 {
				angle--
			}
		}
	}
	return -1
}

func matchingToken(tokens []string, open int, left, right string) int {
	depth := 0
	for i := open; i < len(tokens); i++ {
		if tokens[i] == left {
			depth++
		} else if tokens[i] == right {
			depth--
			if depth == 0 {
				return i
			}
		}
	}
	return -1
}

func matchingBrace(text string, open int) int {
	return matchingChar(text, open, '{', '}')
}

func matchingChar(text string, open int, left, right byte) int {
	depth := 0
	for i := open; i < len(text); i++ {
		if text[i] == left {
			depth++
		} else if text[i] == right {
			depth--
			if depth == 0 {
				return i
			}
		}
	}
	return -1
}

func contains(tokens []string, target string) bool {
	for _, token := range tokens {
		if token == target {
			return true
		}
	}
	return false
}

func isIdentifier(token string) bool {
	if token == "" || !isIdentStart(token[0]) {
		return false
	}
	for i := 1; i < len(token); i++ {
		if !isIdentPart(token[i]) {
			return false
		}
	}
	return true
}

func isIdentStart(value byte) bool {
	return value == '_' || value == '$' ||
		(value >= 'a' && value <= 'z') || (value >= 'A' && value <= 'Z')
}

func isIdentPart(value byte) bool {
	return isIdentStart(value) || (value >= '0' && value <= '9')
}

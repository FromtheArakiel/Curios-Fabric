package main

import "testing"

func TestDetectProfileUsesNearestVersion(t *testing.T) {
	root := `C:\Users\Administrator\Desktop\Curios-Fabric-1.21.1`
	tests := []struct {
		name   string
		source string
		jar    string
		want   string
	}{
		{
			name:   "jar version wins",
			source: root + `\26.3\src\main\java`,
			jar:    `curios-neoforge-17.0.2-26.3.jar`,
			want:   profile26x,
		},
		{
			name:   "nearest source directory wins over workspace name",
			source: root + `\26.3\src\main\java`,
			jar:    `curios.jar`,
			want:   profile26x,
		},
		{
			name:   "legacy 1.20.1",
			source: root + `\1.20.1\src\main\java`,
			jar:    `curios.jar`,
			want:   profile1201,
		},
		{
			name:   "legacy 1.21.1",
			source: root + `\1.21.1\src\main\java`,
			jar:    `curios.jar`,
			want:   profile1211,
		},
	}
	for _, test := range tests {
		t.Run(test.name, func(t *testing.T) {
			if got := detectProfile(test.source, test.jar); got != test.want {
				t.Fatalf("detectProfile() = %q, want %q", got, test.want)
			}
		})
	}
}

func TestPlatformTablesSupportAllProfiles(t *testing.T) {
	upstream := "field public static final EntityCapability < ICuriosItemHandler , Void > INVENTORY"
	local := "field public static final CapabilityKey < ICuriosItemHandler > INVENTORY"
	for _, profile := range allProfiles {
		if _, _, ok := explainType(profile, "internal.CuriosServices", true); !ok {
			t.Fatalf("%s did not map NeoForge internal service", profile)
		}
		if _, _, ok := explainType(profile, "event.CuriosEventBus", false); !ok {
			t.Fatalf("%s did not map Fabric event bus", profile)
		}
		if rule, _ := matchPlatformMember("CuriosCapability", upstream, local, profile); rule == nil {
			t.Fatalf("%s did not map capability member", profile)
		}
	}

	resourceUpstream := "method protected int getCapacity ( int , ItemResource )"
	resourceLocal := "method protected int getStackLimit ( int , ItemStack )"
	if rule, alias := matchPlatformMember(
		"common.inventory.CuriosResourceHandler", resourceUpstream, resourceLocal, profile26x,
	); rule == nil || alias == nil {
		t.Fatalf("26.x resource handler mapping did not include both transfer and alias rules")
	}
	if rule, _ := matchPlatformMember(
		"common.inventory.CuriosResourceHandler", resourceUpstream, resourceLocal, profile1201,
	); rule != nil {
		t.Fatalf("26.x-only ResourceHandler type rule leaked into the 1.20.1 profile")
	}
}

func TestPlatformHeaderEquivalent(t *testing.T) {
	tests := []struct {
		name     string
		upstream string
		local    string
	}{
		{
			name:     "event base becomes event marker",
			upstream: "type public class extends Event",
			local:    "type public class implements ICuriosEvent",
		},
		{
			name:     "cancellable event",
			upstream: "type public class extends LivingEvent implements ICancellableEvent",
			local:    "type public class implements ICancellableCuriosEvent",
		},
		{
			name:     "transfer handler base",
			upstream: "type public class extends ItemStacksResourceHandler",
			local:    "type public class extends ItemStackHandler",
		},
		{
			name:     "serialization marker",
			upstream: "type public interface extends ValueIOSerializable",
			local:    "type public interface",
		},
		{
			name:     "resource handler",
			upstream: "type public interface extends ResourceHandler < ItemResource > , ValueIOSerializable",
			local:    "type public interface extends IItemHandlerModifiable",
		},
	}
	for _, test := range tests {
		t.Run(test.name, func(t *testing.T) {
			if !platformHeaderEquivalent(test.upstream, test.local, profile26x) {
				upPrefix, upBases := headerBases(test.upstream)
				localPrefix, localBases := headerBases(test.local)
				t.Fatalf("not equivalent: upstream=%q/%v local=%q/%v",
					upPrefix, canonicalBases(upBases, profile26x, true),
					localPrefix, canonicalBases(localBases, profile26x, false))
			}
		})
	}
}

func TestCompareClassifiesPlatformChanges(t *testing.T) {
	local := &apiIndex{Types: map[string]*apiType{
		"CuriosCapability": {
			Key:    "CuriosCapability",
			Header: "type public class",
			Members: signatureSet(
				"field public static final CapabilityKey < ICuriosItemHandler > INVENTORY",
				"method public static void register ( )",
			),
		},
		"event.CuriosEventBus": {
			Key: "event.CuriosEventBus", Header: "type public class", Members: signatureSet(),
		},
		"type.capability.ICuriosItemHandler": {
			Key: "type.capability.ICuriosItemHandler", Header: "type public interface", Members: signatureSet(),
		},
	}}
	upstream := &apiIndex{Types: map[string]*apiType{
		"CuriosCapability": {
			Key:    "CuriosCapability",
			Header: "type public class",
			Members: signatureSet(
				"field public static final EntityCapability < ICuriosItemHandler , Void > INVENTORY",
			),
		},
		"internal.CuriosServices": {
			Key: "internal.CuriosServices", Header: "type public interface", Members: signatureSet(),
		},
		"type.capability.ICuriosItemHandler": {
			Key:    "type.capability.ICuriosItemHandler",
			Header: "type public interface",
			Members: signatureSet(
				"method public void missingFromLocal ( )",
			),
		},
	}}

	result := compareAPI(local, upstream, profile26x)
	if len(result.MissingTypes) != 0 || len(result.ExtraTypes) != 0 {
		t.Fatalf("platform-only types were left as differences: missing=%v extra=%v",
			result.MissingTypes, result.ExtraTypes)
	}
	if result.MissingMembers != 1 || result.ExtraMembers != 0 {
		t.Fatalf("unexpected real member count: missing=%d extra=%d",
			result.MissingMembers, result.ExtraMembers)
	}
	if len(result.PlatformChanges) != 4 {
		t.Fatalf("platform mappings = %d, want 4: %#v", len(result.PlatformChanges), result.PlatformChanges)
	}
	if !hasDifferences(result) {
		t.Fatal("unmapped member difference was hidden")
	}
}

func signatureSet(values ...string) map[string]struct{} {
	result := make(map[string]struct{}, len(values))
	for _, value := range values {
		result[value] = struct{}{}
	}
	return result
}

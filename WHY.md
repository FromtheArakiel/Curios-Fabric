## Why Did I Decide to Split compat/ into a Standalone Mod?

After a period of careful consideration, I have ultimately decided to split compat/ (the compatibility module) from the mod itself and maintain it as a separate project. Before making this decision, I thoroughly evaluated the various problems caused by keeping compat/ merged with the main mod, and weighed them against the long-term development plans for this project. Here are the main reasons behind this decision:

**First, inefficient builds and a cumbersome development workflow.** Since compat/ and the mod core are currently merged, every change requires a full rebuild of the entire mod during development. Even modifying a single line of compatibility code means waiting through a lengthy full build process, which significantly slows down development iteration. Moreover, when issues arise, determining whether a problem belongs to the mod core or to a specific compatibility module becomes unnecessarily complicated, adding to debugging costs.

**Second, excessive mod size and a poor user experience.** The inclusion of compat/ makes this mod noticeably larger compared to other similar curio-slot mods. As of now, the latest version has reached over 700 KB, with .java source files belonging to compat/ accounting for more than half of the total file count. Such a large size not only increases the download and update burden on users, but also makes long-term maintenance more difficult.

**Third, conflicting version support strategies.** In my future plans, I intend for CuriosFabric to support a wider range of Minecraft versions in order to reach a broader user base. However, compat/ is expensive to maintain, and I will only provide compatibility support for mainstream versions. If the two remain merged, this divergence in version support strategy will continue to create conflicts.

**Fourth, different licensing requirements.** I want compat/ to be released under the GPLv3 license rather than the LGPLv3 license currently used by the mod core. These two licenses differ in their open-source obligations and usage restrictions, and only by splitting compat/ into a standalone project can I flexibly choose the appropriate license for it.

Considering all of the above, splitting compat/ into a standalone module is a more reasonable choice — both for development efficiency and user experience, and for the sustainable future of this project.

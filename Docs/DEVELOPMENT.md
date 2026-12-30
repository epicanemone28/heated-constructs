# Heated Constructs development

Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21.

## Data generation

`gradlew runData` Both
`gradlew runClientData` Client
`gradlew runServerData` Server

## Optional integrations

The supplied project already contained Jade, JEI and EMI plugins.
They remain optional and are declared in mod metadata.
Jade and EMI are enabled by default in development.

Test JEI independently with `gradlew runClient -PwithEmi=false -PwithJei=true -PwithJade=true`.

Test without integrations using `gradlew runClient -PwithEmi=false -PwithJei=false -PwithJade=false`.

Restart when changing the mod list.

## Debugging and live resources

Run these from the project root in PowerShell. Each game needs its own terminal.

| Purpose | Command | IntelliJ folder |
| --- | --- | --- |
| Normal client or dedicated server | `.\gradlew runClient` or `.\gradlew runServer` | Minecraft |
| Debug client | `.\gradlew runClientDebug` | Debug |
| Debug dedicated server | `.\gradlew runServerDebug` | Debug |
| Generate everything, client or server | `.\gradlew runData`, `.\gradlew runClientData`, `.\gradlew runServerData` | Data Generation |
| GameTest | `.\gradlew runGameTestServer` | Testing |
| Automated live pipeline checks | `.\gradlew liveChecks` or `.\gradlew build` | Gradle verification |

1. Install a Gradle-discoverable JetBrains Runtime 21 JDK with HotswapAgent 2.0.5 in `lib/hotswap/hotswap-agent.jar`. Check discovery with `.\gradlew javaToolchains`.
2. Use **Run** on the client or dedicated server debug configuration. Wait for the JDWP listener. Use **Debug** on Attach Client Debugger (localhost 5005) or Attach Server Debugger (localhost 5006). Startup does not suspend. A parallel compound configuration could race listener startup, so attachment stays explicit.
3. Compile edited Java classes in IntelliJ and use Reload Changed Classes. Body edits normally work with standard HotSwap. JBR supports additional structural edits. Restart for registration, static initialization, mixins, discovery, build settings and unsupported structural changes.
4. Wait for the watcher startup log. Save source files. For a forced full generation run `Set-Content live-regenerate (Get-Date).Ticks` in the project root. The file is a local trigger. Check `run/live-datagen.log` and the game console. On generation failure the next relevant save includes failed work. After exhausted reload retries, fix the resource and save a real change, use F3+T or /reload as applicable, or restart.
5. Stop the games before manual generation, clean, changing optional mods, or changing build configuration. Manual Gradle and IDE resource copies bypass live locks. Avoid two instances of the same side in one game directory.

Only debug runs consume enhancedHotswap, withHotswapAgent, hotswapAgentMode and liveDatagen. Their checked-in values enable the whole chain for debug. Normal, data and GameTest definitions omit it. The former flag-based normal launch has been replaced by dedicated debug tasks. Port overrides require matching changes to the remote attach configurations.

The default maximums are 4G client, 2G dedicated server, 2G datagen and 2G GameTest, controlled by clientHeap, serverHeap, dataHeap and gameTestHeap. An integrated server shares the client heap. Gradle keeps its existing 4G ceiling. Only the datagen maximum was exercised with Minecraft during this audit.

The live settings in gradle.properties control the quiet period (500 ms), wrapper timeout (180 s), retries (two after the initial attempt), diagnostics and profiling. Set live.diagnostics=true for paths and heap summaries. Set live.profile=true before debug startup for a rolling 10 minute, 256 MB JFR recording dumped on normal exit to live-debug.jfr in the game directory. Archive it before the next recording. Inspect with JDK Mission Control or `jfr summary`. To compare sessions, match JVMs using `jcmd -l`, sample each with `jcmd <pid> GC.heap_info` and `Get-Process -Id <pid> | Select-Object WS,CPU`. CPU is cumulative seconds. Compare post-GC floors over equal workloads.

## Implementation and validation report

### Pipeline

The old code walked and read every source once per second, ran two uncached single-use Gradle builds per change and advanced one shared revision before reload success. Each side could reload concurrently. Server state retained a MinecraftServer reference. These are concrete sources of work and overlapping allocations. They do not establish a memory leak.

SourceWatcher registers directories recursively, blocks on NIO events and combines bursts. While Gradle runs, the OS/JDK queues events. Overflow rescans main directory registrations and requests full generation. Generated output is outside the recursive watches. Known rendering, network (except HeatLevel), recipe runtime, integration, screen, menu and block entity code skips generation. Provider package changes select a side. Registry, shared and unfamiliar Java changes conservatively run all. This is a project-specific heuristic. Review the rules if a provider begins reading another runtime class. Authored assets, data and sprites use resource processing. Metadata and build edits need restart.

A single Gradle invocation uses build/live, separate from the active build/resources/main. The liveStage property selects a prerequisite for stageLiveResources. Datagen already depends on processResources, so the final Sync reads the declared main resource sources after generation. This preserves generated metadata and heat textures under the current build. Mirror any future processResources-only transformations in staging. Standard NeoForge providers retain registry lookups, dependencies and cache ownership. No Tooling API, in-game provider execution or private listener calls were added.

ResourceSync inventories assets and data at startup and compares staged and active content on each successful batch. It stores digests, publishes only differences via same-directory atomic moves and deletes absent files only in the processed output. Never hand-edit build/resources/main. Source resources are untouched. Publication is atomic per file. A failed multi-file update can leave partial output until retry. File locks serialize live builds across JVMs and a separate lease serializes publication and coordinated reloads. Both watchers can still run equivalent builds sequentially. External reloads and initial game startup do not participate. Wrapper cancellation relies on Gradle disconnect handling for daemon work. A timed-out daemon task may outlive its wrapper.

ReloadCoordinator queues separate asset and data revisions. Client and server tick handlers use the standard Minecraft futures. Only success advances an active revision. Shutdown invalidates the prior server epoch. New worlds load current data through normal startup. No world or server instance is cached. Failure retries are bounded. A future that never completes can hold the lease until process exit. Listener errors swallowed by Minecraft cannot be inferred from a successful future.

### Optional mods and HotSwap

The runtime selection, versions, compile-only APIs, client/common Sync tasks, filename preservation rules and integrations are unchanged. Existing managed filename patterns can match manually installed similarly named jars. Data and GameTest tasks have separate run directories and no install dependencies.

* EMI 1.1.24 exposes EmiResourceReloadListener and reloadTags, reloadRecipes and reload in EmiReloadManager. Existing logs recorded 3,333 recipes baked in 36 ms and a 48 ms post-reload bake. No second manual refresh is issued.
* JEI 19.76.1.484 was disabled by project default. Cached jars contain ResourceReloadHandler, StartEventObserver and IRecipeManager. No runtime registration was added.
* Sodium 0.8.13 includes SpriteFinderCache and chunk renderers in its nested mod. Sodium Extra 0.9.4 and Reese's Sodium Options 2.2.6 remain installed. Server-only changes avoid requesting client model and atlas reloads.
* Jade 15.10.6 keeps the existing plugin and sync lifecycle. FerriteCore 7.0.3 retains its blockstate cache mixins and deduplicator. No private caches are modified.
* The safe boundary used here is the asset or data pack. Language, model, blockstate, sound, atlas and texture changes use the complete client lifecycle. Recipes, loot, advancements and tags use the server lifecycle. No isolated listener sequence was verified for these versions. Third-party asynchronous work can continue beyond Minecraft's futures.
* JBR 21.0.13.1 loaded the fat agent. A separate loopback JDWP probe changed a method result and then added a field successfully. The reported Log4j2 ModuleClassLoader warning was absent from inspected logs and could not be reproduced in the probe. No warning suppression or agent plugin change was made.

### Measurements on this workstation

| Observation | Result |
| --- | --- |
| Historical game log, generation start to reload queued | 45.528 s |
| Historical wrapper log | 35 s generation plus 9 s processing, 176 ms in providers |
| First isolated full stage | 28 s |
| Subsequent full stages | 12 s and 13 s, configuration cache reused on repeat |
| Client and server stages | 17 s and 12 s respectively |
| Resource-only stages | 1 s twice |
| Final full stage after configuration edits | 15 s |

These are Gradle-reported build durations except the historical game interval. They exclude the new game-side publication and reload. The workloads and daemon state differ. No end-to-end speedup percentage is inferred.

During a separate 14 s profiled build, PID 25068 reached a sampled 569,294,848 byte working set and 47.22 cumulative CPU seconds. Early heap usage was 21,510 KiB of 524,288 KiB committed. The ten-second JFR captured 23 GC events, 185 ms of GC pauses, 2,538 allocation samples and a final recorded post-GC heap of 155.8 MiB with 280 MiB committed. Byte arrays represented 47.22% of sampled allocation pressure. The all-Java sampled working-set sum peaked at 3,146,059,776 bytes including unrelated workers and diagnostic processes. Shared pages can be counted twice. Separately, Gradle daemon 30984 showed 162,528 KiB used, 212,992 KiB committed and 477,573,120 bytes working set. No pre-change process sample exists. Lower peak memory, allocation rate, idle CPU and retained heap improvements remain unproven.

### Verification and limits

Build, liveChecks, configuration cache reuse, debug/normal task preparation and dry runs passed. Ten IntelliJ XML files parsed in four folders. Generated VM arguments contained both debug flags and distinct localhost ports only for debug. The inspected 508-entry production jar contained no development package, live checks, agent or bundled optional jars. Development Java remains a main compile input with Jar exclusion. The new verification source set is separate. No previous test sources were present.

Full and selective generation retained 64 asset files and 58 data files with zero stale removals on unchanged inputs. Automated checks cover Windows create, edit, atomic replacement, rename, delete, ignored backups, new directories, scope merging, digest no-op, add/edit/remove publication, overlapping requests, pending revisions, simulated failure with zero retries and server reset. The expected simulated failure emits an error during a passing check.

No interactive Minecraft session, dedicated world, GameTest execution or IntelliJ attach was completed. Actual startup, publication and reload latency, visual correctness, recipe mutations, optional mod combinations, Jade sync, GPU/native memory, repeated reload retention, classloader retention, watcher overflow injection, forced process timeout, mid-generation failure and simultaneous live games remain unverified. There is no evidence here attributing a leak to HotswapAgent or FerriteCore.

### File inventory

Updated build.gradle, gradle.properties, this guide, the two debug launch XML files, Attach Debugger.run.xml and the existing LiveDatagen, LiveDatagenClient and LiveDatagenServer sources. Added Attach Server Debugger.run.xml, SourceWatcher, ResourceSync, ReloadCoordinator and PublicationLock under the development package, and LiveChecks under src/liveChecks/java. No existing source files were removed. Diagnostic recordings and the standalone probe are local build outputs.

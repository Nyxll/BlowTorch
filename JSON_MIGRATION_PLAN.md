# BTPhoenix v2 XML → v3 JSON Migration Plan

## 1. Context

BTPhoenix's persistence layer (triggers, aliases, timers, speedwalk directions, all 7 responder types, plugin settings/options, window tokens, connection settings, launcher settings) is stored as hand-rolled XML using `android.sax.RootElement`/`Element`/`StartElementListener` for reading and `org.xmlpull.v1.XmlSerializer` for writing. This is one Parser+ElementListener pair per feature (~32 files under `BTPLib/src/com/innovateanyway/btp/`), all following the pattern demonstrated by `alias/AliasData.java`, `alias/AliasParser.java`, `alias/AliasElementListener.java`.

A second, independent embedding mechanism exists for on-screen buttons: Lua tables are serialized via Lua's `serialize()`/`loadstring()` and the resulting strings are embedded as XML CDATA, driven by Lua hooks `OnXmlExport(out)` / `OnPrepareXML(root)` in `BTP_Free/assets/share/lua/5.1/buttonserver.lua`, invoked from `BTPLib/src/com/innovateanyway/btp/service/plugin/Plugin.java` (`scriptXmlExport`) and `BTPLib/src/com/innovateanyway/btp/service/plugin/settings/PluginParser.java` (`load()`, the `OnPrepareXML` call site).

There is already a precedent for a format transition: v1 (`HyperSAXParser`/`HyperSettings`) is still *read* (never written) via a one-time migration triggered by `VersionProbeParser.isLegacy()`, in `Connection.importSettings` (`BTPLib/src/com/innovateanyway/btp/service/Connection.java`, lines ~3497-3867). This plan models the v2→v3 transition on that precedent.

Real users have exported `.xml` settings files via `Connection.exportSettings`/`startExportSequence` and shared them across devices/players — any new format must keep importing those files working indefinitely.

## 2. Goals

- Replace hand-written XML SAX parsing/serialization with hand-written JSON parsing/serialization, **one small `*Parser` class per feature**, preserving the existing "explicit, hand-rolled, no reflection framework" philosophy (CLAUDE.md: simplicity first, surgical changes).
- Zero new runtime dependencies: use `org.json` (bundled in the Android platform since API 1, present at `minSdkVersion 21`).
- Keep `BTP_Free` and `BTP_Aard` buildable and functionally unchanged at every intermediate commit; this is a shared-library (`BTPLib`) change consumed by two live app modules.
- Preserve the ability to import old exported settings files (v1 legacy and v2 XML) indefinitely, mirroring the `HyperSAXParser` precedent.
- Make the migration mechanical for the parallel Robolectric round-trip test effort (Tier 1 tests currently being written against the XML format, e.g. `BTPLib/test/com/innovateanyway/btp/alias/AliasRoundTripTest.java`).

## Non-Goals

- Not introducing Gson, Moshi, or any reflection/annotation-based auto-serialization framework.
- Not redesigning the underlying Java data-model classes (`AliasData`, `TriggerData`, `TimerData`, `SlickButtonData`, `BaseOption` subclasses, etc.) — their fields, getters/setters, `Parcelable` implementations, and `equals()` stay as-is.
- Not changing the plugin/Lua scripting API surface beyond the specific export/import hooks needed for button persistence.
- Not deciding UI/UX questions (export file extension, "Export Settings" dialog copy) — flagged as open questions for Rick.

## 3. Current-State Summary (representative patterns)

**Pattern A — simple flat record (`alias/`):** `AliasParser.registerListeners(Element root, NewItemCallback callback, AliasData current)` attaches a `StartElementListener` to a child `Element`; `AliasElementListener.start(Attributes a)` reads attributes into the shared mutable `current_alias`, copies it, and pushes it into the map via a callback (`callback.addAlias(key, current_alias.copy())`). Writing is `AliasParser.saveAliasToXML(XmlSerializer out, AliasData data)` — plain `startTag`/`attribute`/`endTag` calls. This callback/mutable-scratch-object indirection exists because SAX is a *push* model with no random access.

**Pattern B — composite object with polymorphic children (`trigger/`, `timer/`, `responder/*`):** `TriggerParser.registerListeners(...)` attaches its own `TriggerElementListener`, then delegates to each of the 7 responder parsers (`AckResponderParser`, `ToastResponderParser`, `NotificationResponderParser`, `ScriptResponderParser`, `ReplaceParser`, `ColorActionParser`, `GagActionParser`) to register themselves as children of the same `trigger` `Element`. `TimerParser` duplicates 4 of those same registrations verbatim. Each responder implements a common `TriggerResponder.saveResponderToXML(XmlSerializer)` for polymorphic writing; `TriggerData.getResponders()` holds the resulting list.

**Pattern C — polymorphic settings options (`service/plugin/settings/`):** `BaseOption` is abstract with `abstract void saveToXML(XmlSerializer out)`; concrete types (`BooleanOption`, `StringOption`, `IntegerOption`, `ColorOption`, `ListOption`, `FileOption`, `CallbackOption`, `EncodingOption`) each have a distinct XML **tag name** (not a discriminator attribute) — `PluginParser.attatchListeners` wires `options.getChild("boolean")`, `.getChild("string")`, etc. individually, each with its own `TextElementListener`/`ElementListener`.

**Legacy-migration precedent (`service/Connection.java` `importSettings`, `service/plugin/settings/VersionProbeParser.java`):** `VersionProbeParser.isLegacy()` probes for a generic v1 root element name (`<root>`) using a throwaway `RootElement`; if found, `HyperSAXParser`/`HyperSettings` parses the old file into a **completely different Java object model**, which is then **programmatically merged** into a freshly-loaded default `ConnectionSetttingsParser` object graph (see the `WindowToken.importV1Settings(s)` / `ConnectionSettingsPlugin.importV1Settings(s)` calls, and the manual Lua-table construction for buttons at lines ~3568-3737). If not legacy, `VersionProbeParser.getVersionNumber()` reads the `xmlversion` attribute off the `<btphoenix>` root and dispatches to the (only) supported v2 loader. In **both** branches, `importSettings(..., save=true, ...)` finishes by calling `saveMainSettings()` → `exportSettings()`, which **always writes v2 XML** via `ConnectionSetttingsParser.outputXML(mSettings, mPlugins)` regardless of which version was read — i.e., the writer always emits the newest format; only the reader is multi-version-aware. The v1 writer no longer exists at all.

**Button/Lua CDATA mechanism (`buttonserver.lua`, `Plugin.scriptXmlExport`, `PluginParser.load`):** `Plugin.scriptXmlExport(XmlSerializer out)` calls Lua global `OnXmlExport`, passing the live `XmlSerializer` into Lua via `L.pushJavaObject(out)` — Lua calls `out:startTag(...)`/`out:cdsect(...)` directly. `PluginParser.load()` calls Lua global `OnPrepareXML(root)`, passing a live `android.sax.Element`; Lua registers its own listeners on it via `luajava.createProxy("android.sax.StartElementListener", table)` / `luajava.createProxy("android.sax.TextElementListener", table)`, and a **second** `Xml.parse()` pass (`root2`) is then run so those newly-registered listeners actually fire. **Important finding:** the actual live code path in `buttonserver.lua`'s `OnXmlExport`/`OnPrepareXML` only uses a `selected` text tag plus two CDATA blocks (`buttons` → `serialize(buttonsets)`, `defaults` → `serialize(buttonset_defaults)`), read back via `loadstring(body)()`; the more elaborate per-attribute `bset`/`button` StartElementListeners are present but their invocation in `OnXmlExport` is commented out (dead code, likely vestigial from before the CDATA-blob approach). This narrows the real migration surface for buttons to two opaque serialized-table strings plus one plain string.

## 4. Design

### 4.1 JSON library

Use **`org.json`** (`JSONObject`/`JSONArray`/`JSONException`) — already part of the Android platform at `minSdkVersion 21`, zero new Gradle dependency, zero APK size cost. Explicitly reject Gson/Moshi:
- Gson/Moshi's natural usage mode is reflection- or codegen-based whole-object serialization, which is exactly the "shared serialization framework" CLAUDE.md tells contributors *not* to introduce — it would replace 32 small, readable, hand-written parsers with an opaque annotation-driven black box, the opposite direction from this codebase's style.
- Both add APK size and (for Moshi's codegen path) a Kotlin/kapt or KSP toolchain this all-Java, old-ADK project doesn't have.
- `org.json`'s tree API (`optString`/`optInt`/`optJSONObject`/`optJSONArray`) is a close 1:1 mechanical replacement for SAX `Attributes.getValue(...)` + `Element.getChild(...)`, keeping each `*Parser` class just as self-contained as today.

**Unverified assumption to validate in Phase 0:** confirm `org.json.JSONObject`/`JSONArray` work correctly (not "Stub!"-throwing) under Robolectric 4.16 in this project's actual test setup. Android's bundled `org.json` is a real, functional implementation (not a behavior stub like most `android.*` classes), and Robolectric's shadowed `android-all` jars should provide a working implementation at test time, but this was not empirically verified — it should be a 10-minute spike (one throwaway JUnit test) before committing further to this plan, since it underpins the "zero new dependency" goal. If it somehow fails, the fallback is a **test-only** classpath adjustment, not a runtime dependency (note: the standalone `org.json:json` Maven artifact uses the *same* package/class names as Android's built-in copy and will collide if added directly — do not add it as a blanket dependency).

### 4.2 Replacing the SAX-registration pattern

JSON parses eagerly into a full in-memory tree, so the "attach listeners to a shared `Element`, then run `Xml.parse()` to fire callbacks" indirection is unnecessary — it existed only because SAX is push-based. The natural JSON replacement is direct, synchronous tree navigation, which is *simpler* than what exists today:

- Replace `registerListeners(Element root, NewItemCallback callback, ...)` with a static `fromJson(JSONObject obj) throws JSONException -> T` that **returns** the constructed object directly (no scratch mutable field, no callback interface) — e.g. `AliasData AliasParser.fromJson(JSONObject aliasObj)`. The caller (whatever loop is building the aliases map) does `map.put(key, AliasParser.fromJson(arr.getJSONObject(i)))`.
- Replace `saveXToXML(XmlSerializer out, T data)` with `void XParser.toJson(JSONObject container, T data) throws JSONException`, writing the equivalent key(s) into `container` (or, for list-shaped children, appending a new `JSONObject` into a `JSONArray` the caller owns).
- For composite/polymorphic cases (Pattern B — triggers/timers/responders): each responder type keeps its own tag-equivalent JSON key (`"ack"`, `"color"`, `"gag"`, `"notification"`, `"replace"`, `"script"`, `"toast"`) as an optional child object on the trigger/timer JSON object. `TriggerParser.fromJson`/`toJson` (and `TimerParser`, duplicated as today) check `triggerObj.has("color")` etc. and dispatch to each responder parser's own `fromJson`/`toJson`, exactly mirroring today's per-type delegation, just without the `Element`-registration ceremony. The `TriggerResponder` interface gains a `saveResponderToJson(JSONObject out) throws JSONException` method alongside the existing `saveResponderToXML`.
- For polymorphic options (Pattern C): keep the exact same "grouped by type key" shape XML already uses (an `"options"` JSON object with keys `"boolean"`, `"string"`, `"integer"`, `"color"`, `"list"`, `"file"`, `"callback"`, `"encoding"`, each holding a `JSONArray` of that type's objects) — this is a direct, low-risk translation of the existing tag-per-type XML structure with no new discriminator-field design needed. `BaseOption` gains `abstract void saveToJson(JSONArray containerForType) throws JSONException` alongside `saveToXML`.
- Nested/composite owners (`PluginParser`, `ConnectionSetttingsParser`, `WindowTokenParser`) compose the feature-level `fromJson`/`toJson` calls the same way they compose `registerListeners`/`saveXToXML` calls today — this part of the migration is very mechanical, file by file.

This keeps every feature's parser self-contained and readable, matching CLAUDE.md's explicit guidance ("when adding a new persisted field, follow the existing parser/element-listener pattern for that feature rather than introducing a new approach") — the *shape* of that guidance carries over unchanged, just retargeted at JSON.

### 4.3 Button/Lua hook translation

Two options, presented for Rick to choose between (do not silently pick):

**Option A (recommended for v1 of this migration — minimal risk):** Keep `serialize()`/`loadstring()` exactly as-is on the Lua side; only change the *envelope* from an XML CDATA text node to a JSON string value. `Plugin.scriptJsonExport(JSONObject out)` calls a new Lua global `OnJsonExport(out)` where `out` is a thin Java object Lua can call `.put(String key, String value)` on directly via LuaJava reflection (works out of the box — `org.json.JSONObject.put` is a real public method, no proxy needed). Lua code becomes essentially `out:put("selected", current_set); out:put("buttons", serialize(buttonsets)); out:put("defaults", serialize(buttonset_defaults))`. Reading becomes `String buttons = root.optString("buttons", null); ...` handed to Lua as a plain string, then `loadstring(buttons)()` exactly as today. **This eliminates the two-pass `OnPrepareXML`/second-`Xml.parse()` dance entirely** (no listener registration is needed since JSON is already a random-access tree), simplifying `PluginParser.load()`'s Java glue as a side effect.

**Option B (bigger lift, cleaner end-state):** Add a small Java Lua-table ⇄ `JSONObject`/`JSONArray` converter callable from Lua, so `OnJsonExport()` can `return buttonsets` (a real Lua table) directly and Java recursively converts it, and `OnJsonImport(table)` receives an already-converted Lua table with no `loadstring()` call at all. This is more idiomatic JSON and removes a `loadstring()`-of-persisted-data step (a very minor robustness/security plus, since `loadstring` executes arbitrary Lua source/bytecode from a file a user might hand-edit or receive from another player), but requires a real design decision on Lua's array-vs-map table ambiguity (sequential-integer-keyed table → JSON array vs. general table → JSON object; empty table is inherently ambiguous and needs a convention), and it changes the plugin-author-facing contract, potentially breaking any third-party Lua scripts beyond `buttonserver.lua` that already implement `OnXmlExport`/`OnPrepareXML`.

**Recommend Option A** for this migration (smaller diff, preserves existing Lua logic verbatim except the envelope); flag Option B as a possible future enhancement once JSON is stable.

**Important logistics note:** `buttonserver.lua` is not fully "in this repo" for build purposes — per `CLAUDE.md`, `BTP_Free`/`BTP_Aard`'s `copyButtonEx` Gradle task copies Lua source from a **sibling directory outside this repo** (`../../btscripts/button_ex/src/`) into `assets/share/lua/5.1/`. The actual source of truth for `buttonserver.lua` may live in that external `btscripts` checkout, meaning this phase of the migration requires coordinated changes in a repository this exploration cannot see or plan against in detail — flagged as an open question below.

### 4.4 File-format shape

Top-level JSON object replaces the `<btphoenix xmlversion="2">` root, with an explicit version marker, e.g. `{"btphoenixVersion": 3, "window": {...}, "windows": {...}, "aliases": [...], "directions": [...], "plugins": {...}, ...}`. Field/key names should mirror today's XML tag/attribute names as closely as possible (e.g. `xmlversion` → `btphoenixVersion`, `<window lineSize="10" .../>` → `"window": {"lineSize": 10, ...}`) to keep the translation mechanical and reviewable side-by-side against the existing `res/raw/default_settings.xml`.

**Encoding fidelity decision (flagged as open question below):** today, string-encoded values are inconsistent across features (e.g. `ColorActionParser` writes colors as decimal via `Integer.toString(r.getColor())`, while legacy button-color parsing in `buttonserver.lua` reads hex via `Integer:toHexString`). Recommend that v1 of this migration preserve each field's *existing* string encoding as-is inside JSON string values (i.e., a mechanical "same value, addressed by JSON key instead of XML attribute" swap) rather than normalizing types (e.g., real JSON numbers/booleans instead of `"true"`/`"false"` strings) in the same pass — normalization is tempting but expands the risk surface of this migration considerably and should be a separate, deliberately-reviewed follow-up if wanted at all.

## 5. Backward compatibility / import strategy

Mirror the existing `VersionProbeParser`/`isLegacy()` cascade, extended with one more rung at the front:

1. **Format probe:** peek at the input to decide XML vs. JSON — either sniff the first non-whitespace character (`{` → JSON) or attempt `new JSONObject(...)` in a try/catch and fall through to XML probing on `JSONException`. Byte-sniffing is cheaper and avoids a double-parse attempt on large files; either is fine functionally.
2. **If JSON:** read `btphoenixVersion`; today only `3` would exist, but structure this as a versioned dispatch (like `getVersionNumber()` does today) so a hypothetical v4 has a place to go later.
3. **If XML:** reuse `VersionProbeParser.isLegacy()` **completely unchanged** to detect the v1 `<root>` tag.
   - **v1 legacy:** run the existing `HyperSAXParser`/`HyperSettings` load + programmatic merge-into-fresh-`ConnectionSetttingsParser` path **completely unchanged** — this code only ever produces Java objects; it does not need to know JSON exists.
   - **v2 XML:** run the existing `ConnectionSetttingsParser`/`PluginParser` XML-reading path **completely unchanged** (this is why the v2 XML *readers* must never be deleted, only the *writers* eventually can be, exactly matching how `HyperSAXParser` is kept read-only today for v1).
4. **After load, in all three cases**, the object graph is uniformly in Java objects (`ConnectionSettingsPlugin`, triggers, aliases, timers, window tokens, plugin settings). `Connection.importSettings(..., save=true, ...)`'s existing call to `saveMainSettings()` → `exportSettings()` is updated so its writer emits **JSON**, not XML — meaning the very next save transparently upgrades *any* older file (v1 or v2) to v3 JSON on disk, exactly reproducing today's implicit "any loaded file gets re-saved as v2 XML" behavior, just one format further along.

**External per-plugin descriptor files** (the "shadow copy" files referenced via `mLinkMap`/`Plugin.getFullPath()` in `Connection.exportSettings`, `BTPLib/src/com/innovateanyway/btp/service/Connection.java` lines ~3383-3471) are also independently user-exportable/shareable and need the identical v2-XML-vs-v3-JSON detection treatment — this is not just a main-settings-file concern.

**What gets deleted vs. kept:**
- v2 XML **readers** (`registerListeners`/`ElementListener` implementations across all ~32 features): kept indefinitely (or for a long, Rick-decided deprecation window) — real users have real exported `.xml` files.
- v2 XML **writers** (`saveXToXML`/`saveToXml`/`outputXML` methods): become dead code once the JSON writer is wired in (Phase 4) and can be deleted after a deprecation window, per Rick's call (Phase 5, see below).
- v1 (`HyperSAXParser`) stays exactly as it is today (read-only, permanent) — out of scope for this migration.

## 6. Phasing

**Phase 0 — Spike (no behavior change, not user-visible):**
- Confirm `org.json` round-trips correctly under Robolectric 4.16 in this project's actual `BTPLib/build.gradle` test setup (throwaway test).
- Get Rick's decisions on the open questions in Section 8, especially the button-hook option (A vs B) and whether other Lua scripts beyond `buttonserver.lua` implement `OnXmlExport`/`OnPrepareXML`.

**Phase 1 — Foundation, one representative feature (additive only):**
- Implement `AliasParser.toJson`/`fromJson` alongside (not replacing) `saveAliasToXML`/`registerListeners`, unwired from any real save/load path.
- Add a parallel test (e.g. `AliasJsonRoundTripTest`, structured identically to `AliasRoundTripTest.java` but using `JSONObject` scaffolding instead of `XmlSerializer`/SAX) to validate the pattern end-to-end and serve as the template other features copy.
- App builds and behaves identically; nothing wired up yet.

**Phase 2 — Breadth (additive only, largest phase, should be split into small reviewable increments):**
- Apply the Phase 1 pattern to the remaining ~30 features, in dependency order: leaf types first (`speedwalk/DirectionData`), then each responder type (`responder/ack`, `color`, `gag`, `notification`, `replace`, `script`, `toast`), then the composite types that reference them (`trigger/`, `timer/`), then the `Option` hierarchy (`BooleanOption`…`EncodingOption`), then `WindowToken`/`WindowTokenParser`, then the top-level composers (`Plugin`/`PluginParser`, `ConnectionSetttingsParser`), then `launcher/LauncherSettings`/`LauncherSAXParser`.
- Each feature/pattern-group is an independently revertable, small PR with its own round-trip test, matching Phase 1's template. Old XML path remains the one actually exercised at runtime throughout.

**Phase 3 — Button/Lua bridge:**
- Implement the chosen hook design (`OnJsonExport`/`OnJsonImport` or similar) in `buttonserver.lua` and the corresponding Java glue (`Plugin.scriptJsonExport`, JSON equivalent of `PluginParser.load()`'s `OnPrepareXML` call site).
- **Requires coordination with the external `btscripts` sibling checkout** (per `CLAUDE.md`'s `copyButtonEx` note) if that's where the source-of-truth `buttonserver.lua` actually lives — this repo alone cannot fully plan or test this phase in isolation.

**Phase 4 — Cutover (the only phase with real runtime/user-visible behavior change):**
- Switch `Connection.exportSettings`/`saveMainSettings` to write JSON as the default format (replace the `ConnectionSetttingsParser.outputXML(...)` call site and the per-plugin external export block).
- Switch `Connection.importSettings` to run the format-probe cascade described in Section 5 (JSON-first, falling back through the existing v2-XML/v1-legacy chain unchanged).
- Manually smoke-test export→import round trips in both `BTP_Free` and `BTP_Aard` before/after this phase specifically, since it's the one phase that changes what's actually written to disk on real devices.
- Continue the existing `Log.e("XMLPARSE", ...)` breadcrumb convention (or a new tag) so field-reported import issues remain diagnosable.

**Phase 5 — Cleanup (later, optional, Rick's timeline call):**
- After a deprecation window, remove the now-dead v2 XML *write* methods (keep all v2/v1 *read* methods forever, per the `HyperSAXParser` precedent).

## 7. Testing implications

The parallel Tier 1 Robolectric round-trip effort (e.g. `BTPLib/test/com/innovateanyway/btp/alias/AliasRoundTripTest.java`) will need a rewrite once JSON lands, and this plan is structured to make that rewrite **mechanical**:

- Today's pattern: construct a Java data object → serialize via `XParser.saveXToXML` into a `StringWriter`/`XmlSerializer` → parse it back via `XParser.registerListeners` driven by a JDK `SAXParserFactory`/`XMLReader` (worked around specifically because Robolectric doesn't shadow `android.util.Xml.parse(String, ContentHandler)`, which needs a native Expat parser) → `assertEquals` against the original object.
- Post-JSON pattern: construct the same Java data object → `JSONObject out = new JSONObject(); XParser.toJson(out, in);` → `T roundtripped = XParser.fromJson(out);` → the same `assertEquals(in, out)` line, unchanged. Only the ~10-15 lines of serialization/parsing scaffolding in each test's private `roundTrip(...)` helper change; the object construction and assertions stay byte-for-byte identical, because they were already asserting on Java data objects, not on serialized text — this is exactly the property that makes the swap mechanical, and it's a good sign the existing test author is already following that discipline.
- **Recommendation to communicate to whoever owns the Tier 1 test effort:** keep asserting strictly against Java data objects (already the convention) and avoid ever asserting against literal XML/string output, since that's precisely what would make this future swap non-mechanical. If there's appetite, a shared `RoundTripHarness<T>` test utility (parameterized over an XML-backed or JSON-backed `roundTrip` implementation) could reduce the future rewrite to one shared helper class instead of ~30 individual test files, but that's a nice-to-have, not a requirement — flagging it rather than deciding it.
- New testing risk specific to this migration: validate (Phase 0) that `org.json` behaves correctly under Robolectric before other work depends on it.

## 8. Open Questions / Risks Requiring a Human Decision

1. **Unverified:** does `org.json` (`JSONObject`/`JSONArray`) work correctly under Robolectric 4.16 in this project's test setup? Needs a Phase 0 spike before this plan's "zero new dependency" premise is fully trustworthy.
2. **Button hook design:** Option A (keep `serialize()`/`loadstring()`, change only the XML-CDATA→JSON-string envelope) vs. Option B (real Lua-table⇄JSON conversion utility, dropping `loadstring()` for this path). Recommend A for the initial migration; needs Rick's confirmation given it changes the plugin-author-facing contract either way.
3. **Are there other Lua scripts** (in the external `btscripts` sibling repo, or third-party/community plugins Rick is aware of) that implement `OnXmlExport`/`OnPrepareXML` beyond `buttonserver.lua`? This repo alone cannot answer that, and it materially affects Phase 3 scope and risk.
4. **Export file extension:** keep `.xml` as the exported filename extension even though the content becomes JSON (zero user-facing rename, detection is content-based already so this is safe) vs. switch the default export extension to `.json` (cleaner but touches `Connection.exportSettings`'s `mXMLExtensionMatcher` regex and both app modules' UI copy)? This is a product/UX call, not an engineering one.
5. **Deprecation timeline** for removing the v2 XML *write* path (Phase 5) — how many app versions/months should elapse? Should v1 (`HyperSAXParser`) reading ever be dropped, or is it permanent as it is today?
6. **Options JSON shape:** keep the current "grouped by type key" structure (`{"boolean": [...], "string": [...], ...}`, a direct mirror of today's tag-per-type XML, lowest risk) vs. move to a homogeneous array with a `"type"` discriminator field (more idiomatic JSON, no precedent to mirror, bigger structural change)? Recommend the former; flagging because it's a real design fork, not an obvious mechanical choice.
7. **Should the duplicated responder-registration logic** between `TriggerParser` and `TimerParser` (both wire up ack/toast/notification/script identically) be consolidated into a shared helper during the JSON rewrite, or deliberately kept duplicated to minimize diff/risk per "surgical changes"? Recommend keeping the duplication for the initial port and treating consolidation as a separate, optional follow-up.
8. **Value-encoding fidelity:** preserve each field's existing string encoding exactly as-is (e.g. keep colors as decimal-string, keep booleans as `"true"`/`"false"` strings) for a purely mechanical v1 migration, versus normalizing types to native JSON numbers/booleans in the same pass? Recommend preserving as-is initially; normalization should be a separate, deliberately-scoped follow-up if wanted.
9. **Mixed-content check:** this exploration found no XML fields relying on ordered mixed content (interleaved text and child elements) — everything is attribute-based or single-purpose text/CDATA — but this should be explicitly reconfirmed feature-by-feature during Phase 2 rather than assumed from the sample examined here (`alias`, `trigger`/`timer`/responders, plugin options, buttons).

### Critical Files for Implementation

- `BTPLib/src/com/innovateanyway/btp/alias/AliasParser.java` (and `AliasData.java`/`AliasElementListener.java`) — the Phase 1 template feature
- `BTPLib/src/com/innovateanyway/btp/service/plugin/settings/PluginParser.java` — top-level composition point, and the `OnPrepareXML`/button-hook Java glue (`load()`)
- `BTPLib/src/com/innovateanyway/btp/service/plugin/settings/ConnectionSetttingsParser.java` — top-level connection settings composition, `outputXML` writer entry point
- `BTPLib/src/com/innovateanyway/btp/service/plugin/settings/VersionProbeParser.java` — the model for the new format-probe cascade
- `BTPLib/src/com/innovateanyway/btp/service/Connection.java` (`importSettings`/`exportSettings`/`saveMainSettings`, lines ~3280-3867) — the real cutover point in Phase 4
- `BTPLib/src/com/innovateanyway/btp/service/plugin/Plugin.java` (`scriptXmlExport`) and `BTP_Free/assets/share/lua/5.1/buttonserver.lua` — the button/Lua hook mechanism for Phase 3
- `BTPLib/test/com/innovateanyway/btp/alias/AliasRoundTripTest.java` — the Tier 1 test pattern to replicate/rewrite mechanically

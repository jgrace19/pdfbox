---
name: upgrade-java8-file-to-java11
description: Migrates one PDFBox Java source or test file from Java 8 compatibility to the Java 11 baseline. Use when upgrading a specific .java file, removing Java 8 fallbacks or version checks, replacing JDK-internal access, or reviewing one file for Java 11 readiness.
---

# Upgrade One Java File from Java 8 to Java 11

Migrate exactly one requested `.java` file per pass. Keep behavior unchanged except for paths that cannot run with a Java 11 minimum.

## Constraints

- Use only the current working tree, JDK/Maven documentation, and builds/tests.
- Never inspect or copy from `main`, `trunk`, or another migrated branch.
- Do not bundle dependency upgrades, broad refactors, formatting churn, or Java style modernization.
- Stay within the Java 11 language and API surface. Do not introduce APIs from Java 12+.

## Workflow

### 1. Establish scope

1. Identify the target file, its Maven module, nearby tests, and direct callers.
2. Read the module POM and `parent/pom.xml`.
3. Confirm the effective compiler floor is Java 11:
   - Prefer `<release>11</release>`.
   - Ensure no active profile forces `release`, `source`, or `target` 8.
   - Ensure API-floor checks use Java 11 rather than the Animal Sniffer `java18` signature.

If the shared parent still enforces Java 8, do not claim the file is migrated or introduce Java 11 APIs. Report the parent gate as a prerequisite unless the user separately asks to change it.

### 2. Inventory the target file

Search the file and its focused tests/usages for:

```text
java.specification.version
"1.8"
Java 8
JDK 8
isMinJdk9
sun.misc
sun.print
com.apple.eawt
AccessController
PrivilegedAction
setAccessible
Cleaner
Unsafe
--add-opens
```

Classify every hit:

- **Dead on Java 11**: Java 8-only branches, fallbacks, and skipped tests.
- **Required on Java 11+**: ImageIO, AWT, printing, font, color, or platform workarounds that still apply.
- **Risky on newer JDKs**: JDK internals, deep reflection, and `setAccessible`.
- **Unrelated mention**: Historical comments or numeric values that do not affect compatibility.

### 3. Make the smallest safe change

- Remove only paths proven unreachable with a Java 11 minimum.
- Prefer supported Java 11 APIs over reflective compatibility shims.
- Preserve fallback behavior when no supported equivalent exists; keep clear failure handling.
- Simplify version parsing only when the old-JDK path is gone.
- Update comments that still describe Java 8 behavior.
- Add or update focused tests when behavior changes.

PDFBox-specific cautions:

- `IOUtils` mmap unmapping affects file locks and native-memory cleanup. Test open, close, and unmap behavior.
- Removing `sun.print.SunAlternateMedia` may affect tray-plus-paper-size printing.
- Keep the Java 9+ `Desktop` path when removing Apple EAWT code from debugger files.
- Do not remove ImageIO or rendering workarounds merely because they mention an older JDK.

### 4. Verify

Run the narrowest relevant checks from the repository root:

```bash
mvn -pl <module> -am test
mvn -pl <module> -am verify -Ppedantic
```

When practical, test on:

1. JDK 11, proving the minimum runtime.
2. A newer LTS such as JDK 17 or 21, exposing strong-encapsulation problems.

Re-run the inventory search and justify any remaining compatibility code.

## Report

Return:

1. Target file and module.
2. Java 8 paths removed or retained, with reasons.
3. Behavioral risk, especially reflection or JDK internals.
4. Tests and JDK versions used, with pass/fail results.
5. Parent-build or dependency work explicitly deferred.

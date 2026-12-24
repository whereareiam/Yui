---
title: Building and testing
description: Build Yui, its plugins and the example, and run the tests on every database.
---

Yui is written for Java 25. Run Gradle on a JDK 25 or newer, because the code checks read the sources with the parser of the Java that runs Gradle:

```bash
./gradlew build
```

`build/libs/Yui.jar` is Yui; each plugin's jar is in its `build/libs/`. A build made in CI is versioned as the next release with the commits since the last one and the commit, such as `1.1.0-dev.17+a92e014` (devops' `release/version/resolve`); a release is its own version. A build on your machine takes the same form from git, through toolkit's versioning plugin: the next patch of the last release tag, the commits since and the commit. A plugin's version must be semantic, since Chassis reads no other, so Yui's Gradle plugin stops a build whose version is not. The build checks the module layout (`verifyArchitecture`), the code against toolkit's Shipshape (`verify<Category>`) and, in every module, the Russian and German texts it ships against the English its `@Messages` declare (`verifyTexts`, from `me.whereareiam.yui.texts` of the Gradle plugin), and runs every test. `YuiApplicationTest` starts Yui's whole context with the plugins of this repository.

Database tests run on H2, and on PostgreSQL and MariaDB through Testcontainers when Docker is available; without Docker those are skipped, not failed. The Gradle plugin that builds plugins is its own build, `yui-gradle-plugin/`:

```bash
cd yui-gradle-plugin && ../gradlew test
```

The workflow **Development build** publishes a build to `registry.whereareiam.me/maven/packages` under one version: `yui` (`Yui.jar`), `api`, `common`, and of the plugins their jars (`plugin-onboarding`) and APIs (`onboarding-api`, `links-api`) from the main build, and `yui-gradle-plugin` with the markers of its two ids from its own. A module is published when it applies `packaging-publication`, or `packaging-plugin` for a plugin's jar.

To try a change, start `Yui.jar` with `-Dapp.dir=` pointing at a folder with a test server's `settings.yml`, and copy the plugin jars into its `plugins/`.

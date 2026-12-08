# Publishing to Maven Central

`table-sort-header-renderer` is published to Maven Central through the
Sonatype Central Portal using [njord](https://maveniverse.eu/docs/njord/).
njord stages the release locally (under `~/.njord`), lets you inspect and
validate it, and then uploads it to the Portal.

## Setup

The pom's `distributionManagement` id is `sonatype-central-portal`, the same
server used by the other projects published with njord, so an existing
`~/.m2/settings.xml` and GPG key need no change. That server holds the Central
Portal [user token](https://central.sonatype.org/publish/generate-portal-token/)
and a `configuration` with `njord.publisher` = `sonatype-cp` and
`njord.releaseUrl` = `njord:template:release-sca`. A `pluginGroup` of
`eu.maveniverse.maven.plugins` lets you type `njord:...`.

## Release

Run these in `table-sort-header-renderer/`. A store is named after the
artifact id, like `table-sort-header-renderer-00001`; `njord:list` shows it.
With a single store, `-Dnjord.store` can be left out of `validate` and
`publish`; `list-content` and `drop` always need it.

```
mvn clean deploy -Prelease              ### DON'T FORGET -Prelease
mvn njord:list
mvn njord:list-content -Dnjord.store=table-sort-header-renderer-00001
mvn njord:validate [-Dnjord.details] [-Dnjord.store=table-sort-header-renderer-00001]
mvn njord:publish [-Dnjord.store=table-sort-header-renderer-00001]

=== log into central to push the button. ===
```

- `deploy -Prelease` builds the jar, sources and javadoc jars, signs them, and
  stages them into a local njord store; nothing leaves the machine.
- `validate` checks the Central requirements (signatures, checksums,
  sources/javadoc jars, required POM elements).
- `publish` uploads the store to the Central Portal; on success the local
  store is dropped. The Portal does not release it automatically: press
  **Publish** (or **Drop**) at <https://central.sonatype.com/publishing/deployments>.

## Dropping stores

```
mvn njord:drop -Dnjord.store=table-sort-header-renderer-00001
mvn njord:drop-all -Dnjord.yes
```

Use the `njord.` prefix on these properties: njord ignores a bare `-Dstore=`.

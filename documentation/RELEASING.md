# Releasing XKlaim's Eclipse update site

Use Java 21 and run the Maven wrapper from the repository root. Run the normal
verification build before publishing, since `release-composite` skips tests.

```sh
./mvnw -f xklaim/xklaim.parent/pom.xml verify
```

## Publish the update site

Run the **Deploy p2** GitHub Actions workflow to publish the update site on
GitHub Pages and the packaged IDE distributions on SourceForge. To publish
only the update site from a machine with Git identity configured and SSH push
access to `xklaim-releases`, run the following command.

```sh
./mvnw -f xklaim/xklaim.parent/pom.xml -pl :xklaim.repository -am \
  -Prelease-composite clean deploy
```

The p2 composite Maven plugin fetches the `master` branch, copies the
Tycho-built site into `releases/<qualifiedVersion>/` and registers that release
in `updates/<major>.x/<major>.<minor>.x/`. Each release also replaces `latest/`
with a standalone copy of the same site. The major composite and site root
reference the corresponding update lines. The plugin preserves historical
releases and pushes the updated site. For the snapshot site, use
`-Prelease-composite,release-snapshots`.

## Preview the update site

```sh
./mvnw -f xklaim/xklaim.parent/pom.xml -pl :xklaim.repository -am \
  -Prelease-composite clean deploy -Dp2composite.deploy.dryRun=true -Dshow
```

The preview needs read access to the site repository. Inspect the result in
`xklaim/xklaim.parent/xklaim.repository/target/p2-staging`. Dry-run mode
skips the Git commit and push. The optional `-Dshow` flag logs the resulting
composite children. Builds that stop at `verify`, including the Eclipse and
Jenkins release build checks, finish before staging.

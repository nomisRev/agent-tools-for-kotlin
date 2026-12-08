# Container image

Applies when building, running or publishing the server's container image.

The [plugin sources](../../../examples/container-image) are from the Toolchain 0.12.2
sample at revision `7ecbd3a`. Copy both directories and add
`jib-core = "com.google.cloud.tools:jib-core:0.28.2"` under `[libraries]` in the version catalog.
Compatibility with Tack's 0.14.0 wrapper still needs a build. The plugin-authoring skill
is available as `kotlin-tooling-kotlin-toolchain-plugin-authoring` in `tack.toml`.

## Register

In the sample the two plugin directories sit in the project root and are modules and plugins of
`project.yaml` (whether a module path may point outside the project is not checked):

```yaml
modules:
  - jib-plugin
  - ktor-plugin

plugins:
  - jib-plugin
  - ktor-plugin
```

The server's `module.yaml` enables `ktor-plugin` and describes the image (the sample's shape):

```yaml
plugins:
  ktor-plugin:
    enabled: true
    docker:
      jreVersion: 25
      customBaseImage: gcr.io/distroless/java25
      imageTag: 0.0.1
      localImageName: <name>
      externalRegistry:
        namespace: <registry namespace>
        project: <name>
        credHelper: desktop
```

- Without `customBaseImage` the base is `eclipse-temurin:<jreVersion>-jre`; `jreVersion` defaults
  to the module's JDK version and must be at least `settings.jvm.release`. Set it when
  `customBaseImage` is set.
- The main class is `settings.jvm.mainClass`.
- `platforms` defaults to `linux/amd64`; only `publishImage` builds more than one.
- See `ktor-plugin/src/settings.kt` for the supported `runDocker` options.
- There is no option for an OpenTelemetry Java agent.

## Commands

```
./kotlin do buildImage                    a tarball, build/tasks/*buildImage*/jib-image.tar; no Docker
./kotlin do publishImageToLocalRegistry   into the Docker daemon as localImageName:{latest,imageTag}
./kotlin do publishImage                  push to docker.externalRegistry (required)
./kotlin do runDocker                     publishImageToLocalRegistry, then docker run with portMappings
```

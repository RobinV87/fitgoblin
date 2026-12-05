# GoblinEngine foundation pilot

The optional pilot resolves GoblinEngine Android 0.3.2 and its core dependency from the private GitHub Maven registry. Normal builds remain independent. Configure the goblinengine GitHub Actions environment with a read-only package credential named GOBLINENGINE_TOKEN; do not commit credentials. Restrict the environment to trusted main branch runs. After merge, manually run the authenticated pilot workflow.

For local verification, provide GOBLINENGINE_USER and GOBLINENGINE_TOKEN through the environment and run:

    ./gradlew -PgoblinEnginePilot=true :app:assembleDebug :app:testDebugUnitTest

The existing Room schema, migrations, backup format, signing and release configuration remain unchanged. This pilot verifies dependency compatibility only. Subsequent work should adapt backup validation and document storage without replacing Room or changing existing backup semantics. Do not distribute engine-enabled binaries publicly without authorization.

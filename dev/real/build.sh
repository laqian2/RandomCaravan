unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd "$(dirname "$0")"; S=$(realpath "${1:?server folder}"); J=/usr/lib/jvm/java-25-openjdk-amd64/bin
rm -rf /tmp/drv; mkdir /tmp/drv; $J/javac -nowarn -proc:none -cp "$(ls $S/bundler/versions/*.jar):$(ls $S/bundler/libraries/*.jar | tr '\n' ':')" -d /tmp/drv Driver.java 2>&1 | grep -v ^Note
printf "name: Driver\nversion: '1'\nmain: t.Driver\napi-version: '1.21'\nsoftdepend: [RandomCaravan]\ncommands:\n  t:\n    description: t\n" > /tmp/drv/plugin.yml; $J/jar cf $S/plugins/Driver.jar -C /tmp/drv .

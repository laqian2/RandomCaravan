unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd /tmp/nap; S=${1:-/home/claude/sv}; B=$S/bundler; J=/usr/lib/jvm/java-25-openjdk-amd64/bin; rm -rf o; mkdir o
$J/javac -nowarn -proc:none -cp "$(ls $B/versions/*.jar):$(ls $B/libraries/*.jar | tr '\n' ':')" -d o Nap.java 2>&1 | grep -A2 error
printf "name: Nap\nversion: '1'\nmain: t.Nap\napi-version: '1.21'\ncommands:\n  nap:\n    description: t\n" > o/plugin.yml; $J/jar cf $S/plugins/Nap.jar -C o .

unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd /tmp/lit; S=${1:-/home/claude/sv}; B=$S/bundler; J=/usr/lib/jvm/java-25-openjdk-amd64/bin; rm -rf o; mkdir o
$J/javac -nowarn -proc:none -cp "$(ls $B/versions/*.jar):$(ls $B/libraries/*.jar | tr '\n' ':')" -d o Lit.java 2>&1 | grep -A2 error
printf "name: Lit\nversion: '1'\nmain: t.Lit\napi-version: '1.21'\ncommands:\n  lit:\n    description: t\n" > o/plugin.yml; $J/jar cf $S/plugins/Lit.jar -C o .

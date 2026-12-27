unset JAVA_TOOL_OPTIONS; cd /tmp/isle; rm -rf o; mkdir o; B=/home/claude/sv/bundler; J=/usr/lib/jvm/java-25-openjdk-amd64/bin
$J/javac -nowarn -proc:none -cp "$(ls $B/versions/*.jar):$(ls $B/libraries/*.jar | tr '\n' ':')" -d o Isle.java 2>&1 | grep -v ^Note
printf "name: Isle\nversion: '1'\nmain: t.Isle\napi-version: '1.21'\ncommands:\n  isle:\n    description: t\n" > o/plugin.yml; $J/jar cf /home/claude/iso/plugins/Isle.jar -C o .

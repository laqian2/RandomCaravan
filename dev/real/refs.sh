# 比對用假 API 編的 jar 和用真 Spigot API 編的，呼叫的方法要一模一樣
J=/usr/lib/jvm/java-25-openjdk-amd64/bin; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
for d in pc real; do (cd /tmp/$d; $J/javap -v -p $(find me -name '*.class' | grep -v PaperServer | sort) 2>/dev/null | grep -E '= (Interface)?(Methodref|Fieldref)' | sed 's/.*ref  *[^ ]* *//' | grep bukkit | sort -u) > /tmp/refs.$d; done
diff /tmp/refs.pc /tmp/refs.real && echo "refs same: $(wc -l < /tmp/refs.real)"

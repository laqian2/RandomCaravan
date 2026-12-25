grep -vE '^\s+at (java|com.moj)|Minecraft Services|authlib|UnknownHost|more$|Environment:' | sed -E 's/^\[([0-9:]+)\] \[[^]]*\/(INFO|WARN|ERROR)\]: /\1 \2 /; s/\[Driver\] //'

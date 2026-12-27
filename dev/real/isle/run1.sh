. /tmp/isle/lib.sh; sed -i 's/timeout-time: .*/timeout-time: 1200/' $S/spigot.yml; rm -rf $S/world* $S/plugins/Random*
$C start >/dev/null; say "isle gen"; say "isle save"; till SAVED; grep Isle $S/run.log | tail -2; halt
rm -rf $S/world*; cp /tmp/n/*.jar $S/plugins/
$C start > /dev/null; say "isle gen"; say "isle cmp"; till "FALSE " ; say "isle ponds"; say "isle high"; till HIGHWATER 100; grep "\[Isle" $S/run.log | cut -c1-1300; halt; echo FIN

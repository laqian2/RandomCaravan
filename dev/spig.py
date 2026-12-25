
import re,os,shutil
S='/tmp/stubs';D='/tmp/stubs_sp';shutil.rmtree(D,ignore_errors=True);shutil.copytree(S,D)
shutil.rmtree(D+'/net/kyori');shutil.rmtree(D+'/io/papermc')
def ed(p,ps):
    f=D+'/org/bukkit/'+p;s=open(f).read()
    for a,b in ps:
        assert re.search(a,s),(p,a);s=re.sub(a,lambda m:b,s,count=1)
    open(f,'w').write(s)
ed('command/CommandSender.java',[(r'void sendMessage\(net\.kyori[^;]*;','')])
ed('Nameable.java',[(r'void customName\([^;]*;','')])
ed('inventory/meta/ItemMeta.java',[(r'void displayName\([^;]*;',''),(r'void lore\([^;]*;','')])
ed('Material.java',[(r'public String translationKey\(\)\{[^}]*\}','')])
ed('inventory/ItemStack.java',[(r'public byte\[\] serializeAsBytes\(\)\{[^}]*\}',''),(r'public static ItemStack deserializeBytes\(byte\[\] b\)\{[^}]*\}','')])
ed('inventory/ItemStack.java',[(r'public <T> void setData\(io[^}]*\}','')])
ed('inventory/ItemFlag.java',[('HIDE_ADDITIONAL_TOOLTIP','HIDE_ADDITIONAL_TOOLTIP,HIDE_BUNDLE_CONTENTS')])

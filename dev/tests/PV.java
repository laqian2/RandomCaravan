package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.util.Transformation;import java.nio.file.*;import java.util.*;
/** 把每種營地樣子的積木寫成文字，給 camp_view.py 畫預覽圖。 */
public class PV{public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();Files.createDirectories(Path.of("/tmp/view"));
for(CampSize s:CampSize.values())for(var st:Layout.styles(s)){var c=new Caravan(p,new Location(M.world,0,64,0),new Layout(s,st,false),12,p.rng);var o=new StringBuilder();int n=0;
for(Entity e:M.ents.values()){if(!e.isValid()||e instanceof Player)continue;var l=e.getLocation();if(e instanceof BlockDisplay){n++;var t=(Transformation)M.state.get(e.getUniqueId()).get("setTransformation");o.append("B "+M.state.get(e.getUniqueId()).get("setBlock")+" "+l.getX()+" "+l.getY()+" "+l.getZ()+" "+t.t.x+" "+t.t.y+" "+t.t.z+" "+t.s.x+" "+t.s.y+" "+t.s.z+" "+t.l.ax+" "+t.l.az+" "+l.getYaw()+"\n");}
else o.append("M "+e+" "+l.getX()+" "+l.getY()+" "+l.getZ()+"\n");}
Files.writeString(Path.of("/tmp/view/"+s.id()+"_"+st.id()+".txt"),o);System.out.println("VIEW "+s.id()+" "+st.id()+" "+n);c.remove();}}}

package me.danny.caravan;
import mock.M;import com.sun.net.httpserver.HttpServer;import org.bukkit.*;import org.bukkit.entity.*;import java.io.*;import java.net.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
public class UP{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static byte[] jar(String n,String v)throws Exception{var o=new ByteArrayOutputStream();try(var z=new ZipOutputStream(o)){z.putNextEntry(new ZipEntry("plugin.yml"));z.write(("name: "+n+"\nversion: '"+v+"'\n").getBytes());}return o.toByteArray();}
static Map<String,byte[]> web=new HashMap<>();static int hits;
static void pub(String v,String needs,byte[] j,String sha){web.put("/version.yml",("version: '"+v+"'\nneeds: '"+needs+"'\nsha256: "+sha+"\nnotes:\n  zh: [新東西, 又一個]\n  en: [New thing]\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));web.put("/RandomCaravan.jar",j);}
static CaravanPlugin fresh(String mode)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();if(mode!=null)p.onCommand(a,null,"",new String[]{"set","updates",mode});M.log.clear();return p;}static Player a;
public static void main(String[] z)throws Exception{var s=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);s.createContext("/",e->{hits++;byte[] b=web.get(e.getRequestURI().getPath());e.sendResponseHeaders(b==null?404:200,b==null?-1:b.length);if(b!=null)e.getResponseBody().write(b);e.close();});s.start();AutoUpdate.source="http://127.0.0.1:"+s.getAddress().getPort()+"/";
a=M.ent(Player.class,new Location(M.world,0,64,0));M.players.clear();M.players.add(a);Path up=Path.of("/tmp/x/update/My Caravan.jar");
ok(AutoUpdate.newer("2.18.1","2.18.0")&&AutoUpdate.newer("2.20.0","2.9.9")&&AutoUpdate.newer("3","2.99")&&!AutoUpdate.newer("2.18.0","2.18.0")&&!AutoUpdate.newer("2.17","2.18.0")&&!AutoUpdate.newer("26.3","26.3-R0.1-SNAPSHOT")&&!AutoUpdate.newer("26.3","26.3.1.build.5")&&AutoUpdate.newer("26.4","26.3-R0.1"),"update: compares versions");
byte[] j=jar("RandomCaravan","2.19.0");pub("2.19.0","26.3",j,AutoUpdate.hash(j));
var p=fresh(null);p.updater.check();ok(!Files.exists(up)&&M.log.toString().contains("2.19.0")&&M.log.toString().contains("新東西"),"update: only tells by default "+M.log);
M.log.clear();p.onCommand(a,null,"",new String[]{"update"});ok(Files.exists(up)&&Arrays.equals(Files.readAllBytes(up),j)&&M.log.toString().contains("重開")&&!Files.exists(Path.of("/tmp/x/update.tmp")),"update: command downloads under the current file name "+M.log);int h=hits;p.updater.check();p.onCommand(a,null,"",new String[]{"update"});ok(hits==h+2,"update: not downloaded twice");
byte[] j2=jar("RandomCaravan","2.19.1");pub("2.19.1","26.3",j2,AutoUpdate.hash(j2));M.log.clear();p.onCommand(a,null,"",new String[]{"update"});ok(Arrays.equals(Files.readAllBytes(up),j2)&&M.log.toString().contains("2.19.1"),"update: newer one replaces a waiting download "+M.log);pub("2.19.0","26.3",j,AutoUpdate.hash(j));p=fresh("auto");p.updater.check();ok(Files.exists(up),"update: auto downloads by itself");
p=fresh("off");h=hits;p.updater.check();ok(hits==h&&!Files.exists(up),"update: off never connects");
p=fresh("auto");pub("2.19.0","26.3",j,"00");p.updater.check();ok(!Files.exists(up),"update: broken download refused");
byte[] w=jar("Other","2.19.0");pub("2.19.0","26.3",w,AutoUpdate.hash(w));p.onCommand(a,null,"",new String[]{"update"});ok(!Files.exists(up),"update: another plugin refused "+M.log);
M.log.clear();pub("2.19.0","26.4",j,AutoUpdate.hash(j));p.onCommand(a,null,"",new String[]{"update"});ok(!Files.exists(up)&&M.log.toString().contains("26.4"),"update: waits for a newer server "+M.log);
M.log.clear();pub("2.18.0","26.3",j,AutoUpdate.hash(j));p.onCommand(a,null,"",new String[]{"update"});ok(!Files.exists(up)&&M.log.toString().contains("最新"),"update: already latest "+M.log);
M.log.clear();web.clear();p.onCommand(a,null,"",new String[]{"update"});ok(M.log.toString().contains("404"),"update: missing page is only a message "+M.log);M.log.clear();p.onCommand(a,null,"",new String[]{"set","updates","yes"});ok(M.log.toString().contains("notify"),"update: wrong setting explained");
s.stop(0);U.clean();}}

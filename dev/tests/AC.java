package me.danny.caravan;
public class AC{public static Caravan a(CaravanPlugin p){return p.camps.isEmpty()?null:p.camps.get(0);}static void drop(CaravanPlugin p){p.camps.clear();p.home.here=null;}}

package com.tamix.home.logica;

/** Capitales de provincia y ciudades autónomas, para elegir la del tiempo con el mando sin escribir. */
public final class Ciudades {
    public static final String[] NOMBRES = {
            "A Coruña", "Albacete", "Alicante", "Almería", "Ávila", "Badajoz", "Barcelona", "Bilbao", "Burgos",
            "Cáceres", "Cádiz", "Castellón", "Ceuta", "Ciudad Real", "Córdoba", "Cuenca", "Girona", "Granada",
            "Guadalajara", "Huelva", "Huesca", "Jaén", "Las Palmas", "León", "Lleida", "Logroño", "Lugo", "Madrid",
            "Málaga", "Melilla", "Murcia", "Ourense", "Oviedo", "Palencia", "Palma", "Pamplona", "Pontevedra",
            "Salamanca", "San Sebastián", "Santa Cruz de Tenerife", "Santander", "Segovia", "Sevilla", "Soria",
            "Tarragona", "Teruel", "Toledo", "Valencia", "Valladolid", "Vitoria", "Zamora", "Zaragoza",
    };
    /** Latitud y longitud, en el mismo orden. Dos decimales: para el tiempo sobra. */
    public static final double[][] DONDE = {
            {43.37, -8.40}, {38.99, -1.86}, {38.35, -0.48}, {36.84, -2.46}, {40.66, -4.70}, {38.88, -6.97},
            {41.39, 2.17}, {43.26, -2.93}, {42.34, -3.70}, {39.48, -6.37}, {36.53, -6.29}, {39.99, -0.04},
            {35.89, -5.32}, {38.99, -3.93}, {37.89, -4.78}, {40.07, -2.14}, {41.98, 2.82}, {37.18, -3.60},
            {40.63, -3.17}, {37.26, -6.95}, {42.14, -0.41}, {37.77, -3.79}, {28.12, -15.43}, {42.60, -5.57},
            {41.62, 0.62}, {42.47, -2.45}, {43.01, -7.56}, {40.42, -3.70}, {36.72, -4.42}, {35.29, -2.94},
            {37.99, -1.13}, {42.34, -7.86}, {43.36, -5.85}, {42.01, -4.53}, {39.57, 2.65}, {42.82, -1.64},
            {42.43, -8.64}, {40.97, -5.66}, {43.32, -1.98}, {28.47, -16.25}, {43.46, -3.81}, {40.95, -4.12},
            {37.39, -5.98}, {41.76, -2.47}, {41.12, 1.25}, {40.34, -1.11}, {39.86, -4.02}, {39.47, -0.38},
            {41.65, -4.72}, {42.85, -2.67}, {41.50, -5.75}, {41.65, -0.89},
    };

    private Ciudades() {}

    public static int indice(String nombre) {
        for (int i = 0; i < NOMBRES.length; i++) if (NOMBRES[i].equals(nombre)) return i;
        return -1;
    }
}

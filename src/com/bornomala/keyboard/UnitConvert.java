package com.bornomala.keyboard;

/**
 * Small unit conversions for the keyboard tools panel: length, mass
 * and temperature. Each method converts one named unit pair so the UI
 * never has to carry magic factors. Pure Java so it can be
 * unit-tested on a desktop JVM.
 */
public final class UnitConvert {

    private UnitConvert() { }

    // ------------------------------------------------------------ length

    public static double kmToMiles(double km) { return km * 0.621371192; }
    public static double milesToKm(double miles) { return miles / 0.621371192; }
    public static double metresToFeet(double m) { return m * 3.280839895; }
    public static double feetToMetres(double ft) { return ft / 3.280839895; }
    public static double cmToInches(double cm) { return cm / 2.54; }
    public static double inchesToCm(double in) { return in * 2.54; }

    // -------------------------------------------------------------- mass

    public static double kgToPounds(double kg) { return kg * 2.204622622; }
    public static double poundsToKg(double lb) { return lb / 2.204622622; }

    // ------------------------------------------------------- temperature

    public static double celsiusToFahrenheit(double c) {
        return c * 9.0 / 5.0 + 32.0;
    }

    public static double fahrenheitToCelsius(double f) {
        return (f - 32.0) * 5.0 / 9.0;
    }

    public static double celsiusToKelvin(double c) { return c + 273.15; }
    public static double kelvinToCelsius(double k) { return k - 273.15; }
}

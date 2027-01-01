import com.bornomala.keyboard.UnitConvert;

public class UnitConvertTest {
    static int fail = 0;

    static void checkNear(String name, double got, double expected) {
        boolean ok = Math.abs(got - expected) < 0.001;
        if (!ok) fail++;
        System.out.println((ok ? "PASS" : "FAIL") + "  " + name + " -> " + got
                + (ok ? "" : "   (expected ~" + expected + ")"));
    }

    public static void main(String[] args) {
        checkNear("kmToMiles 10", UnitConvert.kmToMiles(10), 6.214);
        checkNear("milesToKm round trip",
                UnitConvert.milesToKm(UnitConvert.kmToMiles(42)), 42);
        checkNear("metresToFeet 1", UnitConvert.metresToFeet(1), 3.281);
        checkNear("feetToMetres round trip",
                UnitConvert.feetToMetres(UnitConvert.metresToFeet(7.5)), 7.5);
        checkNear("cmToInches 2.54", UnitConvert.cmToInches(2.54), 1);
        checkNear("inchesToCm 12", UnitConvert.inchesToCm(12), 30.48);
        checkNear("kgToPounds 1", UnitConvert.kgToPounds(1), 2.205);
        checkNear("poundsToKg round trip",
                UnitConvert.poundsToKg(UnitConvert.kgToPounds(60)), 60);
        checkNear("celsiusToFahrenheit 100",
                UnitConvert.celsiusToFahrenheit(100), 212);
        checkNear("fahrenheitToCelsius 32",
                UnitConvert.fahrenheitToCelsius(32), 0);
        checkNear("celsiusToKelvin 0", UnitConvert.celsiusToKelvin(0), 273.15);
        checkNear("kelvinToCelsius round trip",
                UnitConvert.kelvinToCelsius(UnitConvert.celsiusToKelvin(25)), 25);

        System.out.println(fail == 0 ? "ALL PASS" : fail + " FAILURES");
        if (fail > 0) System.exit(1);
    }
}

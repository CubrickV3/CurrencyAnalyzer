import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.net.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@SuppressWarnings("deprecation")
public class CurrencyAnalyzer {

    public static void main(String[] args) {
        try {
            List<CurrencyRate> currencyRates = getCurrencyRatesForLast90Days();
            analyzeAndPrintResults(currencyRates);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    public static List<CurrencyRate> getCurrencyRatesForLast90Days() {
        List<CurrencyRate> allRates = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(90);

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            try {
                String dateStr = date.format(formatter);
                List<CurrencyRate> dailyRates = getDailyRates(dateStr);
                allRates.addAll(dailyRates);
                System.out.println("Retrieved data for: " + dateStr);
            } catch (Exception e) {
                System.err.println("Error for date " + date + ": " + e.getMessage());
            }
        }

        return allRates;
    }

    public static List<CurrencyRate> getDailyRates(String date) {
        List<CurrencyRate> rates = new ArrayList<>();

        try {
            String urlStr = "http://www.cbr.ru/scripts/XML_daily_eng.asp?date_req=" + date;
            URL url = new URL(urlStr);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(connection.getInputStream());

            NodeList valuteList = doc.getElementsByTagName("Valute");
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            LocalDate localDate = LocalDate.parse(date, formatter);

            for (int i = 0; i < valuteList.getLength(); i++) {
                Element valute = (Element) valuteList.item(i);

                String charCode = getElementText(valute, "CharCode");
                String name = getElementText(valute, "Name");
                double value = Double.parseDouble(getElementText(valute, "Value").replace(",", "."));
                int nominal = Integer.parseInt(getElementText(valute, "Nominal"));
                double ratePerUnit = value / nominal;

                CurrencyRate rate = new CurrencyRate(localDate, charCode, name, ratePerUnit);
                rates.add(rate);
            }

        } catch (Exception e) {
            System.err.println("Failed to get rates for " + date + ": " + e.getMessage());
        }

        return rates;
    }

    private static String getElementText(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes.getLength() > 0) {
            return nodes.item(0).getTextContent();
        }
        return "";
    }

    public static void analyzeAndPrintResults(List<CurrencyRate> rates) {
        if (rates.isEmpty()) {
            System.out.println("No currency data available");
            return;
        }

        // Находим максимальный курс
        CurrencyRate maxRate = rates.stream()
                .max(Comparator.comparingDouble(CurrencyRate::getRate))
                .orElseThrow();

        // Находим минимальный курс
        CurrencyRate minRate = rates.stream()
                .min(Comparator.comparingDouble(CurrencyRate::getRate))
                .orElseThrow();

        // Вычисляем средний курс
        double averageRate = rates.stream()
                .mapToDouble(CurrencyRate::getRate)
                .average()
                .orElse(0.0);

        // Выводим результаты
        System.out.println("\n" + "=".repeat(70));
        System.out.println("CURRENCY ANALYSIS RESULTS (Last 90 days)");
        System.out.println("=".repeat(70));

        System.out.printf("\nMAXIMUM RATE:%n");
        System.out.printf("Currency: %s (%s)%n", maxRate.getName(), maxRate.getCharCode());
        System.out.printf("Rate: %.4f RUB%n", maxRate.getRate());
        System.out.printf("Date: %s%n", maxRate.getDate());

        System.out.printf("\nMINIMUM RATE:%n");
        System.out.printf("Currency: %s (%s)%n", minRate.getName(), minRate.getCharCode());
        System.out.printf("Rate: %.4f RUB%n", minRate.getRate());
        System.out.printf("Date: %s%n", minRate.getDate());

        System.out.printf("\nAVERAGE RATE:%n");
        System.out.printf("Average rate across all currencies and dates: %.4f RUB%n", averageRate);

        System.out.println("\nStatistics:");
        System.out.printf("Total records processed: %d%n", rates.size());
        System.out.printf("Date range: %s to %s%n",
                rates.stream().map(CurrencyRate::getDate).min(LocalDate::compareTo).get(),
                rates.stream().map(CurrencyRate::getDate).max(LocalDate::compareTo).get());
    }

    static class CurrencyRate {
        private LocalDate date;
        private String charCode;
        private String name;
        private double rate;

        public CurrencyRate(LocalDate date, String charCode, String name, double rate) {
            this.date = date;
            this.charCode = charCode;
            this.name = name;
            this.rate = rate;
        }

        public LocalDate getDate() { return date; }
        public String getCharCode() { return charCode; }
        public String getName() { return name; }
        public double getRate() { return rate; }

        @Override
        public String toString() {
            return String.format("CurrencyRate{date=%s, charCode=%s, name=%s, rate=%.4f}",
                    date, charCode, name, rate);
        }
    }
}
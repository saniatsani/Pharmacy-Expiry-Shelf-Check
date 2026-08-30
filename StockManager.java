import java.time.*;
import java.util.*;
import java.util.stream.*;

/**
 * Manages the medicine stock list.
 * All grouping logic is based on today's date at call time.
 */
public class StockManager {

    public interface ChangeListener { void onChanged(); }

    private final List<Medicine>       stock     = new ArrayList<>(SampleData.load());
    private final List<ChangeListener> listeners = new ArrayList<>();

    // ── Listener wiring ───────────────────────────────────────────
    public void addListener(ChangeListener l) { listeners.add(l); }
    private void fire() { listeners.forEach(ChangeListener::onChanged); }

    // ── Mutations ─────────────────────────────────────────────────
    public void addMedicine(Medicine m) { stock.add(m); fire(); }

    public void markReturned(Medicine m) { m.setReturned(true); fire(); }

    // ── Queries ───────────────────────────────────────────────────
    public List<Medicine> getByStatus(Medicine.Status s) {
        return stock.stream()
                    .filter(m -> m.getStatus() == s)
                    .collect(Collectors.toList());
    }

    public int countByStatus(Medicine.Status s) {
        return (int) stock.stream().filter(m -> m.getStatus() == s).count();
    }

    public double valueByStatus(Medicine.Status s) {
        return stock.stream()
                    .filter(m -> m.getStatus() == s)
                    .mapToDouble(Medicine::getTotalValue)
                    .sum();
    }

    /** All companies present in the stock (sorted), prefixed with "All". */
    public Set<String> companies() {
        TreeSet<String> set = new TreeSet<>();
        set.add("All");
        stock.forEach(m -> set.add(m.getCompany()));
        return set;
    }

    /**
     * Returns the subset of medicines that match the search text and company
     * filter, restricted to the given status.
     */
    public List<Medicine> filtered(Medicine.Status status, String query, String company) {
        String q = query.toLowerCase(Locale.ROOT);
        return getByStatus(status).stream()
            .filter(m -> q.isEmpty()
                      || m.getName().toLowerCase(Locale.ROOT).contains(q)
                      || m.getCompany().toLowerCase(Locale.ROOT).contains(q))
            .filter(m -> "All".equals(company) || m.getCompany().equals(company))
            .collect(Collectors.toList());
    }

    /**
     * Bonus chart: taka value of non-expired stock expiring in each of the
     * next 6 calendar months (starting from the current month).
     */
    public Map<YearMonth, Double> chartData() {
        Map<YearMonth, Double> map = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 6; i++) {
            YearMonth ym = YearMonth.from(today).plusMonths(i);
            double val = stock.stream()
                .filter(m -> !m.isReturned())
                .filter(m -> !m.getExpiryDate().isBefore(today))  // exclude already expired
                .filter(m -> YearMonth.from(m.getExpiryDate()).equals(ym))
                .mapToDouble(Medicine::getTotalValue)
                .sum();
            map.put(ym, val);
        }
        return map;
    }
}

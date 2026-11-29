/**
 * Where the report queries go (kept out of the screens on purpose).
 *
 * The screens already ask the user for the time dimension (day / month / year) and hand it over as a Period:
 *     period.start()  -> first day to include
 *     period.end()    -> first day NOT to include
 * so a query only needs something like:  WHERE some_date >= ? AND some_date < ?
 *
 * Return a Result(columns, rows) to fill the table, or null while a report is not written yet.
 */
public class ReportService implements ReportPanel.Source {

    @Override
    public ReportPanel.Result run(String reportName, ReportPanel.Period period) throws Exception {
        switch (reportName) {
            // TODO: write the queries
            case "Party activity by campaign":
            case "Campaign themes and settings":
            case "Characters by class and level":
            case "Species and class mix":
            case "Items by tier and type":
            case "Items and their rulebook entries":
            case "Rules by category":
            case "Rule usage across items":
            default:
                return null;
        }
    }
}

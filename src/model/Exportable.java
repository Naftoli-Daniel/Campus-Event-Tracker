package model;

/**
 * Interface for objects that can be saved to CSV files or printed in reports.
 */
public interface Exportable {

    /**
     * Formats this object as a single CSV line.
     *
     * @return comma-separated values
     */
    String toCsvRow();

    /**
     * Formats this object as a readable line for exported text reports.
     *
     * @return summary line for reports
     */
    String toReportLine();
}
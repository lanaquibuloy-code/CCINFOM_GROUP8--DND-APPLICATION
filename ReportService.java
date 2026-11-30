import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.List;

/**
 * Contains all report SQL queries for the database application and plugs into
 * {@link ReportPanel.Source} via {@link #run(String, ReportPanel.Period)}.
 */
public class ReportService implements ReportPanel.Source {

    private boolean isAdmin() {
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        return session == null || session.isAdmin();
    }

    private int currentUserId() {
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        return session == null ? -1 : session.id();
    }

    public List<String> getCampaignNames() {
        List<String> list = new ArrayList<>();
        boolean admin = isAdmin();
        int userId = currentUserId();

        String sql = admin
                ? "SELECT DISTINCT campaign_name FROM Campaign " +
                  "WHERE campaign_name IS NOT NULL AND campaign_name <> '' " +
                  "ORDER BY campaign_name"
                : "SELECT DISTINCT campaign_name FROM Campaign " +
                  "WHERE campaign_name IS NOT NULL AND campaign_name <> '' " +
                  "  AND (user_id = ? OR user_id IS NULL) " +
                  "ORDER BY campaign_name";

        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!admin) {
                ps.setInt(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public ReportPanel.Result run(String reportName, ReportPanel.Period period, String campaignFilter) throws Exception {
        if (reportName != null && reportName.equalsIgnoreCase("Item Data")) {
            boolean admin = isAdmin();
            int userId = currentUserId();
            boolean specificCampaign = campaignFilter != null && !"All Campaigns".equals(campaignFilter);

            StringBuilder sql = new StringBuilder(
                "SELECT ca.campaign_name AS Campaign, " +
                "       i.item_name AS Item, " +
                "       i.item_type AS Type, " +
                "       i.item_tier AS Tier, " +
                "       ch.character_name AS Character_Name, " +
                "       u.user_name AS User_Name " +
                "FROM Campaign ca " +
                "LEFT JOIN Character_Campaign cc ON ca.campaign_id = cc.campaign_id " +
                "LEFT JOIN `Character` ch ON cc.character_id = ch.character_id " +
                "LEFT JOIN `User` u ON ch.user_id = u.user_id " +
                "LEFT JOIN Item i ON ch.item_id = i.item_id " +
                "WHERE 1=1 "
            );

            List<Object> params = new ArrayList<>();
            if (specificCampaign) {
                sql.append("AND ca.campaign_name = ? ");
                params.add(campaignFilter);
            }
            if (!admin) {
                sql.append("AND (ch.user_id = ? OR ca.user_id = ? OR (ch.user_id IS NULL AND ca.user_id IS NULL)) ");
                params.add(userId);
                params.add(userId);
            }
            sql.append("ORDER BY ca.campaign_name, i.item_name, ch.character_name");

            return query(sql.toString(), params.toArray());
        }
        return run(reportName, period);
    }

    @Override
    public ReportPanel.Result run(String reportName, ReportPanel.Period period) throws Exception {
        if (reportName == null) {
            return null;
        }

        if (reportName.equalsIgnoreCase("Item Data")) {
            return run(reportName, period, "All Campaigns");
        }

        if (period == null) {
            return null;
        }

        Date startDate = Date.valueOf(period.start());
        Date endDate = Date.valueOf(period.end());
        boolean admin = isAdmin();
        int userId = currentUserId();

        switch (reportName) {
            case "User data":
            case "user data":
            case "User Data":
                if (!admin) {
                    return null;
                }
                return query(
                    "SELECT u.user_name AS Username, " +
                    "       u.user_email AS Email, " +
                    "       u.user_admin AS Is_Admin, " +
                    "       COUNT(DISTINCT ca.campaign_id) AS Campaigns_Created, " +
                    "       COUNT(DISTINCT ch.character_id) AS Characters_Created, " +
                    "       MAX(ch.character_level) AS Highest_Level " +
                    "FROM `User` u " +
                    "LEFT JOIN Campaign ca ON u.user_id = ca.user_id " +
                    "       AND ca.created_at >= ? AND ca.created_at < ? " +
                    "LEFT JOIN `Character` ch ON u.user_id = ch.user_id " +
                    "       AND ch.created_date >= ? AND ch.created_date < ? " +
                    "GROUP BY u.user_id, u.user_name, u.user_email, u.user_admin " +
                    "ORDER BY u.user_name",
                    startDate, endDate, startDate, endDate
                );

            case "Campaign Data":
                if (admin) {
                    return query(
                        "SELECT ca.campaign_name AS Campaign, " +
                        "       ca.campaign_description AS Description, " +
                        "       COUNT(DISTINCT ch.user_id) AS Players_Involved, " +
                        "       GROUP_CONCAT(DISTINCT ch.character_name ORDER BY ch.character_name SEPARATOR ', ') AS Characters " +
                        "FROM Campaign ca " +
                        "LEFT JOIN Character_Campaign cc ON ca.campaign_id = cc.campaign_id " +
                        "LEFT JOIN `Character` ch ON cc.character_id = ch.character_id " +
                        "WHERE ca.created_at >= ? AND ca.created_at < ? " +
                        "GROUP BY ca.campaign_id, ca.campaign_name, ca.campaign_description " +
                        "ORDER BY ca.campaign_name",
                        startDate, endDate
                    );
                }
                return query(
                    "SELECT ca.campaign_name AS Campaign, " +
                    "       ca.campaign_description AS Description, " +
                    "       COUNT(DISTINCT ch.user_id) AS Players_Involved, " +
                    "       GROUP_CONCAT(DISTINCT ch.character_name ORDER BY ch.character_name SEPARATOR ', ') AS Characters " +
                    "FROM Campaign ca " +
                    "LEFT JOIN Character_Campaign cc ON ca.campaign_id = cc.campaign_id " +
                    "LEFT JOIN `Character` ch ON cc.character_id = ch.character_id " +
                    "WHERE ca.created_at >= ? AND ca.created_at < ? " +
                    "  AND (ca.user_id = ? OR ca.user_id IS NULL) " +
                    "GROUP BY ca.campaign_id, ca.campaign_name, ca.campaign_description " +
                    "ORDER BY ca.campaign_name",
                    startDate, endDate, userId
                );

            case "Character Data":
                if (admin) {
                    return query(
                        "SELECT ca.campaign_name AS Campaign, " +
                        "       ch.character_species AS Species, " +
                        "       ch.character_class AS Class, " +
                        "       COUNT(ch.character_id) AS Character_Count, " +
                        "       ROUND(AVG(ch.character_level), 2) AS Avg_Level " +
                        "FROM `Character` ch " +
                        "LEFT JOIN Character_Campaign cc ON ch.character_id = cc.character_id " +
                        "LEFT JOIN Campaign ca ON cc.campaign_id = ca.campaign_id " +
                        "WHERE ch.created_date >= ? AND ch.created_date < ? " +
                        "GROUP BY ca.campaign_id, ca.campaign_name, ch.character_species, ch.character_class " +
                        "ORDER BY Campaign, Species, Class",
                        startDate, endDate
                    );
                }
                return query(
                    "SELECT ca.campaign_name AS Campaign, " +
                    "       ch.character_species AS Species, " +
                    "       ch.character_class AS Class, " +
                    "       COUNT(ch.character_id) AS Character_Count, " +
                    "       ROUND(AVG(ch.character_level), 2) AS Avg_Level " +
                    "FROM `Character` ch " +
                    "LEFT JOIN Character_Campaign cc ON ch.character_id = cc.character_id " +
                    "LEFT JOIN Campaign ca ON cc.campaign_id = ca.campaign_id " +
                    "WHERE ch.created_date >= ? AND ch.created_date < ? " +
                    "  AND (ch.user_id = ? OR ch.user_id IS NULL) " +
                    "GROUP BY ca.campaign_id, ca.campaign_name, ch.character_species, ch.character_class " +
                    "ORDER BY Campaign, Species, Class",
                    startDate, endDate, userId
                );

            default:
                return null;
        }
    }

    private ReportPanel.Result query(String sql, Object... params) throws Exception {
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                String[] columns = new String[colCount];
                for (int c = 1; c <= colCount; c++) {
                    columns[c - 1] = meta.getColumnLabel(c);
                }

                List<Object[]> rows = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[colCount];
                    for (int c = 1; c <= colCount; c++) {
                        Object val = rs.getObject(c);
                        row[c - 1] = (val == null) ? "NULL" : val;
                    }
                    rows.add(row);
                }
                return new ReportPanel.Result(columns, rows);
            }
        }
    }
}
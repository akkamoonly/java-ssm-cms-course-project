
package edu.course.lab.cms.content.spi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;

/** 在 A 尚未合入时，按相同语义直接查询 lab_type。null 视为未指定，合法。 */
public class JdbcLabTypeCatalog implements LabTypeCatalog {
    private final DataSource dataSource;

    public JdbcLabTypeCatalog(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean isValid(Long labTypeId) {
        if (labTypeId == null) {
            return true;
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM lab_type WHERE id = ?")) {
            statement.setLong(1, labTypeId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("查询实验室类别失败", exception);
        }
    }
}

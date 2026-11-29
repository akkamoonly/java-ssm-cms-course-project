
package edu.course.lab.cms.content.spi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;

/** 在 B 尚未合入时，按相同语义直接查询 cms_category。 */
public class JdbcCategoryCatalog implements CategoryCatalog {
    private static final int MAX_DEPTH = 64;
    private final DataSource dataSource;

    public JdbcCategoryCatalog(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<CategoryView> findById(long categoryId) {
        return loadAll().stream().filter(item -> item.id() == categoryId).findFirst();
    }

    @Override
    public boolean isPublishable(long categoryId) {
        Map<Long, CategoryView> all = indexById(loadAll());
        return publishable(categoryId, all);
    }

    @Override
    public List<Long> effectiveCategoryIds(long parentId) {
        Map<Long, CategoryView> all = indexById(loadAll());
        List<Long> ids = new ArrayList<>();
        if (parentId == 0) {
            for (CategoryView item : all.values()) {
                if (publishable(item.id(), all)) {
                    ids.add(item.id());
                }
            }
            return ids;
        }
        if (!publishable(parentId, all)) {
            return List.of();
        }
        ids.add(parentId);
        collectDescendants(parentId, all, ids);
        return ids;
    }

    private void collectDescendants(long parentId, Map<Long, CategoryView> all, List<Long> ids) {
        for (CategoryView item : all.values()) {
            if (item.parentId() == parentId && publishable(item.id(), all)) {
                ids.add(item.id());
                collectDescendants(item.id(), all, ids);
            }
        }
    }

    private static boolean publishable(long categoryId, Map<Long, CategoryView> all) {
        Long current = categoryId;
        for (int depth = 0; depth < MAX_DEPTH && current != null && current != 0L; depth++) {
            CategoryView item = all.get(current);
            if (item == null || !item.enabled()) {
                return false;
            }
            current = item.parentId();
        }
        return current != null && current == 0L;
    }

    private static Map<Long, CategoryView> indexById(List<CategoryView> items) {
        Map<Long, CategoryView> index = new LinkedHashMap<>();
        for (CategoryView item : items) {
            index.put(item.id(), item);
        }
        return index;
    }

    private List<CategoryView> loadAll() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, parent_id, name, sort_order, enabled FROM cms_category");
             ResultSet rows = statement.executeQuery()) {
            List<CategoryView> items = new ArrayList<>();
            while (rows.next()) {
                items.add(new CategoryView(
                        rows.getLong("id"),
                        rows.getLong("parent_id"),
                        rows.getString("name"),
                        rows.getInt("sort_order"),
                        rows.getBoolean("enabled")));
            }
            return items;
        } catch (SQLException exception) {
            throw new IllegalStateException("查询分类失败", exception);
        }
    }
}

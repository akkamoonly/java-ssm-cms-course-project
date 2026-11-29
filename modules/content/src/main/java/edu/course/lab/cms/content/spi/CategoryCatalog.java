
package edu.course.lab.cms.content.spi;

import java.util.List;
import java.util.Optional;

/** 分类查询 SPI，语义对齐 B 的 CategoryQueryService。 */
public interface CategoryCatalog {
    Optional<CategoryView> findById(long categoryId);

    /** 分类及其全部祖先都存在且启用时才可以作为发布目标。 */
    boolean isPublishable(long categoryId);

    /** 取有效子孙 ID（含自身）；parentId 为 0 时返回全部有效分类。 */
    List<Long> effectiveCategoryIds(long parentId);
}

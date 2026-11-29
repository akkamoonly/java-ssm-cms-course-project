
package edu.course.lab.cms.content.spi;

/** 分类只读快照，语义对齐 B 的 CategorySnapshot。 */
public record CategoryView(long id, long parentId, String name, int sortOrder, boolean enabled) {
}

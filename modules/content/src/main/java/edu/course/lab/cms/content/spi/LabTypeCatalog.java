
package edu.course.lab.cms.content.spi;

/** 实验室类别有效性查询，语义对齐 A 的 LabTypeService.isValid。null 视为未指定，合法。 */
public interface LabTypeCatalog {
    boolean isValid(Long labTypeId);
}


package edu.course.lab.cms.content;

/** 与 A 的 IdentityPermissions 对齐，使用冒号形式的 article:* 标识。 */
public final class ContentPermissions {
    public static final String ARTICLE_CREATE = "article:create";
    public static final String ARTICLE_SUBMIT = "article:submit";
    public static final String ARTICLE_REVIEW = "article:review";
    public static final String ARTICLE_PUBLISH = "article:publish";

    private ContentPermissions() {
    }
}

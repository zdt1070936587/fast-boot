package com.fastboot.cs.infrastructure;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;

/**
 * 租户里的一条客服参考资料。
 *
 * <p>落在租户数据面的 {@code cs_reference}。普通租户靠 {@code tenant_id} 分开，VIP 和超级 VIP 靠各自的 Schema 或数据库分开。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
@TableName("cs_reference")
public class CsReferenceEntity {

    /** 主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属租户。写入时取当前租户上下文。 */
    private Long tenantId;

    /** 场景。PRESALE 为售前，AFTERSALE 为售后。 */
    private String scene;

    /** 给人看的短标题。 */
    private String title;

    /** 回复时允许引用的正文。 */
    private String content;

    /** 写入时间，由数据库默认填充。 */
    private Instant createdAt;

    /**
     * @return 主键
     */
    public Long getId() {
        return id;
    }

    /**
     * @param id 主键
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * @return 租户主键
     */
    public Long getTenantId() {
        return tenantId;
    }

    /**
     * @param tenantId 租户主键
     */
    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    /**
     * @return 场景编码
     */
    public String getScene() {
        return scene;
    }

    /**
     * @param scene 场景编码
     */
    public void setScene(String scene) {
        this.scene = scene;
    }

    /**
     * @return 标题
     */
    public String getTitle() {
        return title;
    }

    /**
     * @param title 标题
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * @return 正文
     */
    public String getContent() {
        return content;
    }

    /**
     * @param content 正文
     */
    public void setContent(String content) {
        this.content = content;
    }

    /**
     * @return 创建时间
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * @param createdAt 创建时间
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

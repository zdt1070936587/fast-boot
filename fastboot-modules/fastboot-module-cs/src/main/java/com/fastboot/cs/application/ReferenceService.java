package com.fastboot.cs.application;

import com.fastboot.common.error.BizException;
import com.fastboot.cs.infrastructure.CsReferenceEntity;
import com.fastboot.cs.infrastructure.CsReferenceMapper;
import com.fastboot.starter.tenant.TenantContext;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 维护当前租户的售前和售后资料，并在回复时提供只读清单。
 *
 * <p>添加和删除立即生效。下一次生成回复会重新读取，不缓存旧资料。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
@Service
public class ReferenceService implements ReferenceCatalog {

    private final CsReferenceMapper references;

    /**
     * @param references 参考资料表
     */
    public ReferenceService(CsReferenceMapper references) {
        this.references = references;
    }

    /**
     * 列出当前租户的资料。
     *
     * @return 按写入顺序排列的资料
     */
    public List<CsReferenceEntity> list() {
        requireTenant();
        return references.listInOrder();
    }

    /**
     * 新增一条资料。
     *
     * @param scene PRESALE 或 AFTERSALE
     * @param title 标题
     * @param content 可引用的正文
     * @return 刚写入的行
     */
    public CsReferenceEntity add(String scene, String title, String content) {
        Long tenantId = requireTenant();
        String normalized = normalizeScene(scene);
        CsReferenceEntity row = new CsReferenceEntity();
        row.setTenantId(tenantId);
        row.setScene(normalized);
        row.setTitle(title.trim());
        row.setContent(content.trim());
        references.insert(row);
        return row;
    }

    /**
     * 删除当前租户的一条资料。其它租户的同号主键删不到。
     *
     * @param id 资料主键
     */
    public void delete(long id) {
        requireTenant();
        if (references.deleteById(id) == 0) {
            throw new BizException(404, "没有这条参考");
        }
    }

    @Override
    public List<ReferencePiece> listForReply() {
        return list().stream()
                .map(row -> new ReferencePiece(row.getScene(), row.getTitle(), row.getContent()))
                .toList();
    }

    private static Long requireTenant() {
        Long tenantId = TenantContext.id();
        if (tenantId == null) {
            throw new BizException(400, "缺少租户上下文");
        }
        return tenantId;
    }

    /**
     * 只接受售前和售后两种场景。
     *
     * @param scene 调用方传入的场景
     * @return 规范后的场景编码
     */
    public static String normalizeScene(String scene) {
        if (scene == null) {
            throw new BizException(400, "请选择售前或售后");
        }
        String value = scene.trim().toUpperCase();
        if (!"PRESALE".equals(value) && !"AFTERSALE".equals(value)) {
            throw new BizException(400, "请选择售前或售后");
        }
        return value;
    }
}

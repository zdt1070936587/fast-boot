package com.fastboot.cs.interfaces;

import com.fastboot.common.api.R;
import com.fastboot.cs.application.ReferenceService;
import com.fastboot.cs.infrastructure.CsReferenceEntity;
import com.fastboot.cs.interfaces.dto.ReferenceResponse;
import com.fastboot.cs.interfaces.dto.SaveReferenceRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前租户的客服资料。
 *
 * <p>登录后才能添加、查看和删除。资料按会话里的租户隔离，售前和售后共用这一组接口。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
@RestController
@RequestMapping("/api/cs/references")
public class ReferenceController {

    private final ReferenceService references;

    /**
     * @param references 资料维护
     */
    public ReferenceController(ReferenceService references) {
        this.references = references;
    }

    /**
     * 列出当前租户的资料。
     *
     * @return 按写入顺序排列的资料
     */
    @GetMapping
    public R<List<ReferenceResponse>> list() {
        return R.ok(references.list().stream().map(ReferenceController::view).toList());
    }

    /**
     * 新增一条资料。下一次回复就会读到它。
     *
     * @param request 场景、标题和正文
     * @return 刚写入的资料
     */
    @PostMapping
    public R<ReferenceResponse> add(@Valid @RequestBody SaveReferenceRequest request) {
        return R.ok(view(references.add(request.scene(), request.title(), request.content())));
    }

    /**
     * 删除一条资料。删除后不再进入回复提示词。
     *
     * @param id 资料主键
     * @return 空数据
     */
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable long id) {
        references.delete(id);
        return R.ok(null);
    }

    private static ReferenceResponse view(CsReferenceEntity row) {
        return new ReferenceResponse(row.getId(), row.getScene(), row.getTitle(), row.getContent(), row.getCreatedAt());
    }
}

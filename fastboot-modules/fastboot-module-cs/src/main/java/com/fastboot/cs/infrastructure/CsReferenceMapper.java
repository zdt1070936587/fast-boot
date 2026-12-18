package com.fastboot.cs.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 客服参考资料的数据访问。
 *
 * <p>查询和删除都走租户行插件。普通租户会自动加上 {@code tenant_id}，其它隔离方式不再追加。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
@Mapper
public interface CsReferenceMapper extends BaseMapper<CsReferenceEntity> {

    /**
     * 按写入顺序列出当前租户的资料。
     *
     * @return 资料行，没有时为空列表
     */
    default List<CsReferenceEntity> listInOrder() {
        return selectList(Wrappers.<CsReferenceEntity>lambdaQuery().orderByAsc(CsReferenceEntity::getId));
    }
}

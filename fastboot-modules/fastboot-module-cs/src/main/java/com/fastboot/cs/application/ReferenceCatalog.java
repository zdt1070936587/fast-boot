package com.fastboot.cs.application;

import java.util.List;

/**
 * 当前租户可引用的售前和售后资料。
 *
 * <p>回复时只读这个端口。添加和删除由维护服务完成，客服回复不负责改资料。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
public interface ReferenceCatalog {

    /**
     * 列出当前租户的全部参考资料，按写入顺序排列。
     *
     * @return 售前和售后资料。还没有维护过时为空列表
     */
    List<ReferencePiece> listForReply();
}

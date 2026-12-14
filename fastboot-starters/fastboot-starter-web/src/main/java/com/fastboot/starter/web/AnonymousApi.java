package com.fastboot.starter.web;

import java.util.List;

/**
 * 匿名入口声明。
 *
 * <p>上层模块用它公布自己不需要登录的路径。安全模块只收集这些路径并加入 Sa-Token 的放行名单，不引用具体业务类型。
 * 这样企业微信回调可以匿名进入，而安全启动器不必依赖企业微信模块。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@FunctionalInterface
public interface AnonymousApi {

    /**
     * 返回本模块需要放行的路径。
     *
     * <p>路径使用 Spring 的 Ant 风格，例如 {@code /api/wecom/kf/**}。安全模块会把各模块返回的路径合并。
     *
     * @return 不需要登录的路径列表
     */
    List<String> paths();
}

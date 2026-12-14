package com.fastboot.starter.tenant;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.fastboot.common.error.BizException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

public class FastbootTenantLineInnerInterceptor extends TenantLineInnerInterceptor {

    public FastbootTenantLineInnerInterceptor(TenantProperties properties) {
        super(
                new TenantLineHandler() {
                    @Override
                    public Expression getTenantId() {
                        Long id = TenantContext.id();
                        if (id == null) {
                            throw new BizException(400, "缺少租户上下文");
                        }
                        return new LongValue(id);
                    }

                    @Override
                    public String getTenantIdColumn() {
                        return "tenant_id";
                    }

                    @Override
                    public boolean ignoreTable(String tableName) {
                        return TenantLinePolicy.ignore(
                                TenantContext.route(), tableName, properties.getIgnoreTables());
                    }
                });
    }
}

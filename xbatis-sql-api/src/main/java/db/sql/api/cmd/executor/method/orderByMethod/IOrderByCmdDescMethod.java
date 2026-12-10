/*
 *  Copyright (c) 2024-2026, Ai东 (abc-127@live.cn) xbatis.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License").
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS,WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and limitations under the License.
 *
 */

package db.sql.api.cmd.executor.method.orderByMethod;


import db.sql.api.Cmd;

import java.util.List;
import java.util.function.Supplier;

public interface IOrderByCmdDescMethod<SELF extends IOrderByCmdDescMethod, COLUMN extends Cmd> extends IOrderByCmdMethod<SELF, COLUMN> {

    default SELF orderByDesc(COLUMN column) {
        return this.orderBy(descOrderByDirection(), column);
    }

    default SELF orderByDesc(boolean when, COLUMN column) {
        return this.orderBy(when, descOrderByDirection(), column);
    }

    default SELF orderByDesc(Supplier<COLUMN> supplier) {
        COLUMN column = supplier.get();
        if (column == null) {
            return (SELF) this;
        }
        return this.orderBy(descOrderByDirection(), column);
    }

    default SELF orderByDesc(boolean when, Supplier<COLUMN> supplier) {
        if (!when) {
            return (SELF) this;
        }
        return this.orderByDesc(supplier);
    }

    @SuppressWarnings("unchecked")
    default SELF orderByDesc(COLUMN... columns) {
        return this.orderBy(descOrderByDirection(), columns);
    }

    @SuppressWarnings("unchecked")
    default SELF orderByDesc(boolean when, COLUMN... columns) {
        if (!when) {
            return (SELF) this;
        }
        return this.orderBy(descOrderByDirection(), columns);
    }

    default <C extends COLUMN> SELF orderByDesc(List<C> columns) {
        return this.orderBy(descOrderByDirection(), columns);
    }

    default <C extends COLUMN> SELF orderByDesc(boolean when, List<C> columns) {
        if (!when) {
            return (SELF) this;
        }
        return this.orderBy(descOrderByDirection(), columns);
    }
}

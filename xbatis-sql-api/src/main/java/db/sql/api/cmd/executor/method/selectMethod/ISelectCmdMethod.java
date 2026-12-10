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

package db.sql.api.cmd.executor.method.selectMethod;


import db.sql.api.Cmd;

import java.util.List;
import java.util.function.Supplier;

public interface ISelectCmdMethod<SELF extends ISelectCmdMethod, COLUMN extends Cmd> {

    SELF select(COLUMN column);

    default SELF select(boolean when, COLUMN column) {
        if (!when) {
            return (SELF) this;
        }
        return this.select(column);
    }

    default SELF select(Supplier<COLUMN> supplier) {
        COLUMN column = supplier.get();
        if (column == null) {
            return (SELF) this;
        }
        return this.select(column);
    }

    default SELF select(boolean when, Supplier<COLUMN> supplier) {
        if (!when) {
            return (SELF) this;
        }
        return this.select(supplier);
    }

    @SuppressWarnings("unchecked")
    default SELF select(COLUMN... columns) {
        return this.select(true, columns);
    }

    @SuppressWarnings("unchecked")
    default SELF select(boolean when, COLUMN... columns) {
        if (!when) {
            return (SELF) this;
        }
        for (COLUMN column : columns) {
            this.select(column);
        }
        return (SELF) this;
    }

    default <C extends COLUMN> SELF select(List<C> columns) {
        for (COLUMN column : columns) {
            this.select(column);
        }
        return (SELF) this;
    }

    default <C extends COLUMN> SELF select(boolean when, List<C> columns) {
        if (!when) {
            return (SELF) this;
        }
        return this.select(columns);
    }
}

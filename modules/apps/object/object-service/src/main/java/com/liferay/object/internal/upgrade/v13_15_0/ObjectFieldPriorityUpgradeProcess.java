/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.v13_15_0;

import com.liferay.object.internal.upgrade.BasePriorityUpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;

/**
 * @author Mario Gomes
 */
public class ObjectFieldPriorityUpgradeProcess
	extends BasePriorityUpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		upgradePriority("objectFieldId", "ObjectField");
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.addColumns("ObjectField", "priority INTEGER")
		};
	}

}
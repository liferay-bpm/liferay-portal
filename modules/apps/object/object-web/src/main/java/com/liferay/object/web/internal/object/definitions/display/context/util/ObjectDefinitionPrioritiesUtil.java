/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.object.definitions.display.context.util;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.web.internal.display.context.helper.ObjectRequestHelper;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;

/**
 * @author Igor Franca
 */
public class ObjectDefinitionPrioritiesUtil {

	public static String getEditObjectDefinitionPrioritiesURL(
		ObjectDefinition objectDefinition,
		ObjectRequestHelper objectRequestHelper) {

		if (!FeatureFlagManagerUtil.isEnabled(
				objectDefinition.getCompanyId(), "LPD-110248")) {

			return null;
		}

		return PortletURLBuilder.createRenderURL(
			objectRequestHelper.getLiferayPortletResponse()
		).setMVCRenderCommandName(
			"/object_definitions/edit_object_definition_priorities"
		).setParameter(
			"objectDefinitionId", objectDefinition.getObjectDefinitionId()
		).setWindowState(
			LiferayWindowState.POP_UP
		).buildString();
	}

}
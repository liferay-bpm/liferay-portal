/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.lists.web.internal.util;

import com.liferay.dynamic.data.lists.constants.DDLRecordConstants;
import com.liferay.dynamic.data.lists.model.DDLRecord;
import com.liferay.dynamic.data.lists.model.DDLRecordVersion;
import com.liferay.dynamic.data.lists.service.DDLRecordVersionServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.ParamUtil;

import jakarta.portlet.PortletRequest;

import java.util.Objects;

/**
 * @author Brian Wulbern
 */
public class DDLRecordVersionUtil {

	public static DDLRecordVersion getRecordVersion(
			DDLRecord record, PortletRequest portletRequest)
		throws PortalException {

		if (record == null) {
			return null;
		}

		if (Objects.equals(
				ParamUtil.getString(portletRequest, "mvcPath"),
				"/view_record.jsp")) {

			return DDLRecordVersionServiceUtil.getRecordVersion(
				record.getRecordId(),
				ParamUtil.getString(
					portletRequest, "version",
					DDLRecordConstants.VERSION_DEFAULT));
		}

		DDLRecordVersion latestRecordVersion = record.getLatestRecordVersion();

		return DDLRecordVersionServiceUtil.getRecordVersion(
			latestRecordVersion.getRecordVersionId());
	}

}
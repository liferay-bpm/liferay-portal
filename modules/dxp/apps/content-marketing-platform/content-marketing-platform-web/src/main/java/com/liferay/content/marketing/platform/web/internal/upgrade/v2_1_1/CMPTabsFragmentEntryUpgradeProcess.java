/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.v2_1_1;

import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Larissa Ribeiro
 */
public class CMPTabsFragmentEntryUpgradeProcess extends UpgradeProcess {

	public CMPTabsFragmentEntryUpgradeProcess(
		CompanyLocalService companyLocalService,
		FragmentEntryLocalService fragmentEntryLocalService,
		GroupLocalService groupLocalService) {

		_companyLocalService = companyLocalService;
		_fragmentEntryLocalService = fragmentEntryLocalService;
		_groupLocalService = groupLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeFragmentEntry);
	}

	private void _updateCSS(
			String idColumnName, PreparedStatement selectPreparedStatement,
			String updateSQL)
		throws Exception {

		try (PreparedStatement updatePreparedStatement =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection, updateSQL);
			ResultSet resultSet = selectPreparedStatement.executeQuery()) {

			while (resultSet.next()) {
				updatePreparedStatement.setString(
					1,
					StringUtil.replace(
						resultSet.getString("css"),
						new String[] {
							".component-tabs .navigation-bar-light " +
								".navbar-toggler {",
							".component-tabs .navigation-bar-light " +
								".icon-caret-bottom {",
							".component-tabs .navigation-bar-light .nav-link",
							"color: #272833", "solid #272833", "color: #6b6c7e"
						},
						new String[] {
							".component-tabs .navigation-bar-light " +
								".navbar-toggler.navbar-toggler-link {",
							".component-tabs .navigation-bar-light " +
								".navbar-toggler .icon-caret-bottom {",
							".component-tabs .navigation-bar-light " +
								".navbar-nav .nav-link",
							"color: var(--gray-900, #272833)",
							"solid var(--gray-900, #272833)",
							"color: var(--gray-600, #6b6c7e)"
						}));
				updatePreparedStatement.setLong(
					2, resultSet.getLong("ctCollectionId"));
				updatePreparedStatement.setLong(
					3, resultSet.getLong(idColumnName));

				updatePreparedStatement.addBatch();
			}

			updatePreparedStatement.executeBatch();
		}
	}

	private void _upgradeFragmentEntry(long companyId) throws Exception {
		Group group = _groupLocalService.fetchGroup(
			companyId, GroupConstants.CMS);

		if (group == null) {
			return;
		}

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.fetchFragmentEntry(
				group.getGroupId(), "tabs");

		if (fragmentEntry == null) {
			return;
		}

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select ctCollectionId, fragmentEntryId, css from " +
					"FragmentEntry where groupId = ? and fragmentEntryKey = " +
						"?")) {

			preparedStatement.setLong(1, group.getGroupId());
			preparedStatement.setString(2, "tabs");

			_updateCSS(
				"fragmentEntryId", preparedStatement,
				"update FragmentEntry set css = ? where ctCollectionId = ? " +
					"and fragmentEntryId = ?");
		}

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select ctCollectionId, fragmentEntryLinkId, css from " +
					"FragmentEntryLink where fragmentEntryERC = ? and " +
						"fragmentEntryScopeERC is null and groupId = ?")) {

			preparedStatement.setString(
				1, fragmentEntry.getExternalReferenceCode());
			preparedStatement.setLong(2, group.getGroupId());

			_updateCSS(
				"fragmentEntryLinkId", preparedStatement,
				"update FragmentEntryLink set css = ? where ctCollectionId = " +
					"? and fragmentEntryLinkId = ?");
		}
	}

	private final CompanyLocalService _companyLocalService;
	private final FragmentEntryLocalService _fragmentEntryLocalService;
	private final GroupLocalService _groupLocalService;

}
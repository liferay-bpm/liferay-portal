/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Mario Gomes
 */
public abstract class BasePriorityUpgradeProcess extends UpgradeProcess {

	protected void upgradePriority(
			String primaryKeyColumnName, String tableName)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select objectFieldId as primaryKey, createDate, ",
					"objectDefinitionId, 1 as objectField, case when name in ",
					"('createDate', 'creator', 'displayDate', ",
					"'expirationDate', 'externalReferenceCode', 'id', ",
					"'modifiedDate', 'reviewDate', 'status') then 1 else 0 ",
					"end as metadata from ObjectField union all select ",
					"objectRelationshipId, createDate, objectDefinitionId1, ",
					"0, 0 from ObjectRelationship order by ",
					"objectDefinitionId, metadata desc, createDate, ",
					"primaryKey"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update ", tableName, " set priority = ? where ",
						primaryKeyColumnName, " = ?"));

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			long objectDefinitionId = 0;
			boolean objectField = tableName.equals("ObjectField");
			int priority = 0;

			while (resultSet.next()) {
				if (objectDefinitionId != resultSet.getLong(
						"objectDefinitionId")) {

					objectDefinitionId = resultSet.getLong(
						"objectDefinitionId");
					priority = 0;
				}

				priority += 1000;

				if (objectField != (resultSet.getInt("objectField") == 1)) {
					continue;
				}

				preparedStatement2.setInt(1, priority);
				preparedStatement2.setLong(2, resultSet.getLong("primaryKey"));

				preparedStatement2.addBatch();
			}

			preparedStatement2.executeBatch();
		}
	}

}
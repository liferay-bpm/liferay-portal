/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.admin.rest.internal.resource.v1_0.util;

import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.search.legacy.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.searcher.SearchRequestBuilder;
import com.liferay.portal.search.sort.FieldSort;
import com.liferay.portal.search.sort.SortOrder;
import com.liferay.portal.search.sort.Sorts;

/**
 * @author Mario Gomes
 */
public class PrioritySortUtil {

	public static void setSorts(
		long companyId, SearchContext searchContext,
		SearchRequestBuilderFactory searchRequestBuilderFactory, Sorts sorts) {

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-110248")) {
			return;
		}

		FieldSort fieldSort = sorts.field(
			Field.getSortableFieldName(Field.PRIORITY), SortOrder.ASC);

		fieldSort.setMissing("0");

		SearchRequestBuilder searchRequestBuilder =
			searchRequestBuilderFactory.builder(searchContext);

		searchRequestBuilder.sorts(
			fieldSort, sorts.field(Field.ENTRY_CLASS_PK, SortOrder.ASC));
	}

}
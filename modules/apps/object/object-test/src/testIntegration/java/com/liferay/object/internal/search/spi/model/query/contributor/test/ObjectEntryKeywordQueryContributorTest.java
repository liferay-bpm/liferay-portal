/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.search.spi.model.query.contributor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.rest.test.util.ObjectEntryTestUtil;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.searcher.SearchResponse;
import com.liferay.portal.search.searcher.Searcher;
import com.liferay.portal.search.test.rule.SearchTestRule;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class ObjectEntryKeywordQueryContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testContribute() throws Exception {
		String keywords = RandomTestUtil.randomString();

		ObjectDefinition objectDefinition1 =
			_addObjectDefinitionWithObjectEntry(keywords);

		SearchResponse searchResponse = _search(keywords);

		int count = _countNestedQueries(searchResponse);

		Assert.assertTrue(count > 0);

		Assert.assertEquals(1, searchResponse.getTotalHits());

		ObjectDefinition objectDefinition2 =
			_addObjectDefinitionWithObjectEntry(keywords);

		searchResponse = _search(keywords);

		Assert.assertEquals(count, _countNestedQueries(searchResponse));
		Assert.assertEquals(2, searchResponse.getTotalHits());

		searchResponse = _search(keywords, objectDefinition1.getClassName());

		count = _countNestedQueries(searchResponse);

		Assert.assertTrue(count > 0);

		Assert.assertEquals(1, searchResponse.getTotalHits());

		searchResponse = _search(
			keywords, objectDefinition1.getClassName(),
			objectDefinition2.getClassName());

		Assert.assertEquals(count, _countNestedQueries(searchResponse));
		Assert.assertEquals(2, searchResponse.getTotalHits());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition1);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition2);
	}

	@Rule
	public SearchTestRule searchTestRule = new SearchTestRule();

	private ObjectDefinition _addObjectDefinitionWithObjectEntry(
			String keywords)
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						objectFieldName
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntryTestUtil.addObjectEntry(
			objectDefinition, objectFieldName,
			RandomTestUtil.randomString() + StringPool.SPACE + keywords);

		return objectDefinition;
	}

	private int _countNestedQueries(SearchResponse searchResponse) {
		return StringUtil.count(
			searchResponse.getRequestString(), "\"nestedFieldArray\"");
	}

	private SearchResponse _search(String keywords, String... entryClassNames)
		throws Exception {

		return _searcher.search(
			_searchRequestBuilderFactory.builder(
			).companyId(
				TestPropsValues.getCompanyId()
			).entryClassNames(
				entryClassNames
			).queryString(
				keywords
			).build());
	}

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private SearchRequestBuilderFactory _searchRequestBuilderFactory;

	@Inject
	private Searcher _searcher;

}
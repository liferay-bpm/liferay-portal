/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.search.spi.model.query.contributor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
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
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.util.Collections;

import org.junit.After;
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
		new LiferayIntegrationTestRule();

	@After
	public void tearDown() throws Exception {
		if (_alphaObjectDefinition != null) {
			_objectDefinitionLocalService.deleteObjectDefinition(
				_alphaObjectDefinition);
		}

		if (_betaObjectDefinition != null) {
			_objectDefinitionLocalService.deleteObjectDefinition(
				_betaObjectDefinition);
		}
	}

	@Test
	public void testContribute() throws Exception {
		_alphaObjectDefinition = _addObjectDefinition();
		_betaObjectDefinition = _addObjectDefinition();

		String keywords = RandomTestUtil.randomString();

		SearchResponse searchResponse = _search(
			keywords, _alphaObjectDefinition.getClassName());

		String requestString = searchResponse.getRequestString();

		int count = StringUtil.count(requestString, "\"nestedFieldArray\"");

		Assert.assertTrue(count > 0);

		searchResponse = _search(
			keywords, _alphaObjectDefinition.getClassName(),
			_betaObjectDefinition.getClassName());

		requestString = searchResponse.getRequestString();

		Assert.assertEquals(
			requestString, count,
			StringUtil.count(requestString, "\"nestedFieldArray\""));
	}

	@Rule
	public SearchTestRule searchTestRule = new SearchTestRule();

	private ObjectDefinition _addObjectDefinition() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).indexedAsKeyword(
						false
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).build()));

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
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

	private ObjectDefinition _alphaObjectDefinition;
	private ObjectDefinition _betaObjectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private SearchRequestBuilderFactory _searchRequestBuilderFactory;

	@Inject
	private Searcher _searcher;

}
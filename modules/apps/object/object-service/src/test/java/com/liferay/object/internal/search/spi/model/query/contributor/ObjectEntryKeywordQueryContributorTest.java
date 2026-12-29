/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.search.spi.model.query.contributor;

import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectView;
import com.liferay.object.model.ObjectViewColumn;
import com.liferay.object.model.bag.ObjectFieldBag;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectViewLocalService;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.search.BooleanClause;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.MatchQuery;
import com.liferay.portal.kernel.search.NestedQuery;
import com.liferay.portal.kernel.search.Query;
import com.liferay.portal.kernel.search.QueryTerm;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.TermQuery;
import com.liferay.portal.kernel.search.TermsQuery;
import com.liferay.portal.kernel.search.WildcardQuery;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.search.filter.TermsFilter;
import com.liferay.portal.kernel.search.query.FieldQueryFactory;
import com.liferay.portal.kernel.search.query.FieldQueryFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.LocalizationUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.language.LanguageImpl;
import com.liferay.portal.search.asset.SearchableAssetClassNamesProvider;
import com.liferay.portal.search.constants.SearchContextAttributes;
import com.liferay.portal.search.localization.SearchLocalizationHelper;
import com.liferay.portal.search.searcher.SearchRequest;
import com.liferay.portal.search.spi.model.query.contributor.KeywordQueryContributor;
import com.liferay.portal.search.spi.model.query.contributor.helper.KeywordQueryContributorHelper;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.LocalizationImpl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Nícolas Moura
 * @author Yuri Monteiro
 */
public class ObjectEntryKeywordQueryContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_fieldQueryFactorySnapshot = ReflectionTestUtil.getFieldValue(
			FieldQueryFactoryUtil.class, "_fieldQueryFactorySnapshot");

		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(new LanguageImpl());

		LocalizationUtil localizationUtil = new LocalizationUtil();

		localizationUtil.setLocalization(new LocalizationImpl());

		FieldQueryFactory fieldQueryFactory = Mockito.mock(
			FieldQueryFactory.class);

		Mockito.when(
			fieldQueryFactory.createQuery(
				Mockito.anyString(), Mockito.anyString(), Mockito.anyBoolean(),
				Mockito.anyBoolean())
		).thenAnswer(
			invocationOnMock -> new MatchQuery(
				invocationOnMock.getArgument(0, String.class),
				invocationOnMock.getArgument(1, String.class))
		);

		ReflectionTestUtil.setFieldValue(
			FieldQueryFactoryUtil.class, "_fieldQueryFactorySnapshot",
			new Snapshot<FieldQueryFactory>(
				FieldQueryFactoryUtil.class, FieldQueryFactory.class) {

				@Override
				public FieldQueryFactory get() {
					return fieldQueryFactory;
				}

			});
	}

	@After
	public void tearDown() {
		ReflectionTestUtil.setFieldValue(
			FieldQueryFactoryUtil.class, "_fieldQueryFactorySnapshot",
			_fieldQueryFactorySnapshot);
	}

	@Test
	@TestInfo("LPD-118338")
	public void testContribute() throws Exception {
		_testContributeWithAssigneeObjectField();
		_testContributeWithEntryClassPKKeywords();
		_testContributeWithFileExtension();
		_testContributeWithIncludeAttachments();
		_testContributeWithInnerHits();
		_testContributeWithLocalizedObjectEntryTitle();
		_testContributeWithLocalizedObjectFields();
		_testContributeWithLuceneSyntax();
		_testContributeWithMultipleObjectDefinitions();
		_testContributeWithMultipleTextObjectFields();
		_testContributeWithNestedIndexedObjectField();
		_testContributeWithNonlocalizedField();
		_testContributeWithObjectEntryTitle();
		_testContributeWithObjectFieldsGroups();
		_testContributeWithQuotedKeywords();
		_testContributeWithSameObjectFieldNames();
		_testContributeWithSearchByObjectView();
		_testContributeWithoutObjectDefinitions();
		_testContributeWithoutSearchRequest();
	}

	private void _assertAssigneeQueries(List<Query> queries, String token) {
		Assert.assertEquals(1, _countNestedQueries(queries));

		List<Query> assigneeQueries = _getAssigneeBooleanQueryClauses(queries);

		Assert.assertEquals(
			assigneeQueries.toString(), 2, assigneeQueries.size());

		MatchQuery matchQuery = null;
		TermQuery termQuery = null;

		for (Query assigneeQuery : assigneeQueries) {
			if (assigneeQuery instanceof MatchQuery) {
				matchQuery = (MatchQuery)assigneeQuery;
			}
			else if (assigneeQuery instanceof TermQuery) {
				termQuery = (TermQuery)assigneeQuery;
			}
		}

		QueryTerm queryTerm = termQuery.getQueryTerm();

		Assert.assertEquals(
			"nestedFieldArray.value_keyword_lowercase", queryTerm.getField());
		Assert.assertEquals(
			StringUtil.toLowerCase(token), queryTerm.getValue());

		Assert.assertEquals(
			"nestedFieldArray.value_text", matchQuery.getField());
		Assert.assertEquals(token, matchQuery.getValue());
	}

	private SearchContext _buildSearchContext(Locale locale) {
		SearchContext searchContext = new SearchContext();

		searchContext.setAndSearch(false);
		searchContext.setAttribute(
			"search.request", new SearchRequest(searchContext));
		searchContext.setAttribute("searchByObjectView", Boolean.FALSE);
		searchContext.setLocale(locale);

		searchContext.getQueryConfig();

		return searchContext;
	}

	private List<Query> _contribute(
			KeywordQueryContributorHelper keywordQueryContributorHelper,
			String keywords, ObjectDefinition... objectDefinitions)
		throws Exception {

		BooleanQuery modelBooleanQuery = _getModelBooleanQuery(
			keywordQueryContributorHelper, keywords, objectDefinitions);

		if (modelBooleanQuery == null) {
			return Collections.emptyList();
		}

		List<BooleanClause<Query>> booleanClauses = modelBooleanQuery.clauses();

		BooleanClause<Query> booleanClause = booleanClauses.getLast();

		BooleanQuery objectEntriesBooleanQuery =
			(BooleanQuery)booleanClause.getClause();

		return TransformUtil.transform(
			objectEntriesBooleanQuery.clauses(), BooleanClause::getClause);
	}

	private List<Query> _contribute(
			KeywordQueryContributorHelper keywordQueryContributorHelper,
			String keywords,
			ObjectEntryKeywordQueryContributor
				objectEntryKeywordQueryContributor)
		throws Exception {

		ArgumentCaptor<Query> argumentCaptor = ArgumentCaptor.forClass(
			Query.class);

		objectEntryKeywordQueryContributor.contribute(
			keywords, _mockBooleanQuery(argumentCaptor),
			keywordQueryContributorHelper);

		return argumentCaptor.getAllValues();
	}

	private int _countNestedQueries(List<Query> queries) {
		int count = 0;

		for (Query query : queries) {
			if (!(query instanceof NestedQuery)) {
				continue;
			}

			count++;
		}

		return count;
	}

	private ObjectEntryKeywordQueryContributor
		_createObjectEntryKeywordQueryContributor(
			ObjectDefinition objectDefinition) {

		return new ObjectEntryKeywordQueryContributor(
			objectDefinition, Mockito.mock(ObjectFieldLocalService.class),
			Mockito.mock(ObjectViewLocalService.class),
			_mockSearchLocalizationHelper());
	}

	private ObjectEntryKeywordQueryContributor
		_createSharedObjectEntryKeywordQueryContributor(
			ObjectDefinition... objectDefinitions) {

		List<String> classNames = new ArrayList<>();
		ServiceTrackerMap<String, KeywordQueryContributor> serviceTrackerMap =
			Mockito.mock(ServiceTrackerMap.class);

		for (ObjectDefinition objectDefinition : objectDefinitions) {
			String className = objectDefinition.getClassName();

			classNames.add(className);

			ObjectEntryKeywordQueryContributor
				objectEntryKeywordQueryContributor =
					_createObjectEntryKeywordQueryContributor(objectDefinition);

			Mockito.when(
				serviceTrackerMap.getService(className)
			).thenReturn(
				objectEntryKeywordQueryContributor
			);
		}

		SearchableAssetClassNamesProvider searchableAssetClassNamesProvider =
			Mockito.mock(SearchableAssetClassNamesProvider.class);

		Mockito.when(
			searchableAssetClassNamesProvider.getClassNames(Mockito.anyLong())
		).thenReturn(
			classNames.toArray(new String[0])
		);

		return new ObjectEntryKeywordQueryContributor(
			_mockSearchLocalizationHelper(), searchableAssetClassNamesProvider,
			serviceTrackerMap);
	}

	private List<Query> _getAssigneeBooleanQueryClauses(List<Query> queries) {
		for (Query query : queries) {
			if (!(query instanceof NestedQuery)) {
				continue;
			}

			NestedQuery nestedQuery = (NestedQuery)query;

			BooleanQuery nestedBooleanQuery =
				(BooleanQuery)nestedQuery.getQuery();

			for (BooleanClause<Query> booleanClause :
					nestedBooleanQuery.clauses()) {

				Query innerQuery = booleanClause.getClause();

				if (!(innerQuery instanceof BooleanQuery)) {
					continue;
				}

				BooleanQuery assigneeBooleanQuery = (BooleanQuery)innerQuery;

				List<Query> assigneeQueries = new ArrayList<>();

				for (BooleanClause<Query> assigneeClause :
						assigneeBooleanQuery.clauses()) {

					assigneeQueries.add(assigneeClause.getClause());
				}

				return assigneeQueries;
			}
		}

		return Collections.emptyList();
	}

	private Set<String> _getEntryClassNames(Query query) {
		if (!(query instanceof BooleanQuery)) {
			return Collections.emptySet();
		}

		BooleanQuery booleanQuery = (BooleanQuery)query;

		BooleanFilter booleanFilter = booleanQuery.getPreBooleanFilter();

		if (booleanFilter == null) {
			return Collections.emptySet();
		}

		List<BooleanClause<Filter>> booleanClauses =
			booleanFilter.getMustBooleanClauses();

		BooleanClause<Filter> booleanClause = booleanClauses.get(0);

		TermsFilter termsFilter = (TermsFilter)booleanClause.getClause();

		Assert.assertEquals(Field.ENTRY_CLASS_NAME, termsFilter.getField());

		return SetUtil.fromArray(termsFilter.getValues());
	}

	private List<Query> _getEntryClassPKQueries(List<Query> queries) {
		return ListUtil.filter(
			queries,
			query -> ListUtil.isNotEmpty(
				_getValues(Field.ENTRY_CLASS_PK, query)));
	}

	private List<Query> _getFilteredQueries(List<Query> queries) {
		List<Query> filteredQueries = new ArrayList<>();

		for (Query query : queries) {
			Set<String> entryClassNames = _getEntryClassNames(query);

			if (entryClassNames.isEmpty()) {
				continue;
			}

			BooleanQuery booleanQuery = (BooleanQuery)query;

			for (BooleanClause<Query> booleanClause : booleanQuery.clauses()) {
				filteredQueries.add(booleanClause.getClause());
			}
		}

		return filteredQueries;
	}

	private List<String> _getInnerHitsNames(List<Query> queries) {
		return TransformUtil.transform(
			queries,
			query -> {
				if (!(query instanceof NestedQuery)) {
					return null;
				}

				NestedQuery nestedQuery = (NestedQuery)query;

				if (!nestedQuery.isInnerHitsEnabled()) {
					return null;
				}

				return nestedQuery.getInnerHitsName();
			});
	}

	private Set<String> _getMatchQueryFields(List<Query> queries) {
		Set<String> matchQueryFields = new HashSet<>();

		for (Query query : queries) {
			if (query instanceof BooleanQuery) {
				BooleanQuery booleanQuery = (BooleanQuery)query;

				matchQueryFields.addAll(
					_getMatchQueryFields(
						TransformUtil.transform(
							booleanQuery.clauses(), BooleanClause::getClause)));
			}
			else if (query instanceof MatchQuery) {
				MatchQuery matchQuery = (MatchQuery)query;

				matchQueryFields.add(matchQuery.getField());
			}
			else if (query instanceof NestedQuery) {
				NestedQuery nestedQuery = (NestedQuery)query;

				matchQueryFields.addAll(
					_getMatchQueryFields(
						Collections.singletonList(nestedQuery.getQuery())));
			}
		}

		return matchQueryFields;
	}

	private BooleanQuery _getModelBooleanQuery(
			KeywordQueryContributorHelper keywordQueryContributorHelper,
			String keywords, ObjectDefinition... objectDefinitions)
		throws Exception {

		List<Query> queries = _contribute(
			keywordQueryContributorHelper, keywords,
			_createSharedObjectEntryKeywordQueryContributor(objectDefinitions));

		if (queries.isEmpty()) {
			return null;
		}

		Assert.assertEquals(queries.toString(), 1, queries.size());

		return (BooleanQuery)queries.get(0);
	}

	private List<String> _getNestedValues(
		String fieldName, List<Query> queries) {

		List<String> values = new ArrayList<>();

		for (Query query : queries) {
			values.addAll(_getNestedValues(fieldName, query));
		}

		return values;
	}

	private List<String> _getNestedValues(String fieldName, Query query) {
		if (query instanceof BooleanQuery) {
			BooleanQuery booleanQuery = (BooleanQuery)query;

			List<String> values = new ArrayList<>();

			for (BooleanClause<Query> booleanClause : booleanQuery.clauses()) {
				values.addAll(
					_getNestedValues(fieldName, booleanClause.getClause()));
			}

			return values;
		}

		if (query instanceof NestedQuery) {
			NestedQuery nestedQuery = (NestedQuery)query;

			return _getNestedValues(fieldName, nestedQuery.getQuery());
		}

		return _getValues(fieldName, query);
	}

	private List<String> _getObjectEntryTitleWildcardValues(
		List<Query> queries) {

		return TransformUtil.transform(
			queries,
			query -> {
				if (!(query instanceof WildcardQuery)) {
					return null;
				}

				WildcardQuery wildcardQuery = (WildcardQuery)query;

				QueryTerm queryTerm = wildcardQuery.getQueryTerm();

				if (!Objects.equals(queryTerm.getField(), "objectEntryTitle")) {
					return null;
				}

				return queryTerm.getValue();
			});
	}

	private List<String> _getValues(String fieldName, Query query) {
		if (query instanceof TermQuery) {
			TermQuery termQuery = (TermQuery)query;

			QueryTerm queryTerm = termQuery.getQueryTerm();

			if (Objects.equals(queryTerm.getField(), fieldName)) {
				return Collections.singletonList(queryTerm.getValue());
			}
		}

		if (query instanceof TermsQuery) {
			TermsQuery termsQuery = (TermsQuery)query;

			if (Objects.equals(termsQuery.getField(), fieldName)) {
				return termsQuery.getValues();
			}
		}

		return Collections.emptyList();
	}

	private BooleanQuery _mockBooleanQuery(ArgumentCaptor<Query> argumentCaptor)
		throws Exception {

		BooleanQuery booleanQuery = Mockito.mock(BooleanQuery.class);

		Mockito.when(
			booleanQuery.add(
				argumentCaptor.capture(), Mockito.any(BooleanClauseOccur.class))
		).thenReturn(
			null
		);

		return booleanQuery;
	}

	private KeywordQueryContributorHelper _mockKeywordQueryContributorHelper() {
		return _mockKeywordQueryContributorHelper(LocaleUtil.US);
	}

	private KeywordQueryContributorHelper _mockKeywordQueryContributorHelper(
		Locale locale) {

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			Mockito.mock(KeywordQueryContributorHelper.class);

		Mockito.when(
			keywordQueryContributorHelper.getSearchContext()
		).thenReturn(
			_buildSearchContext(locale)
		);

		return keywordQueryContributorHelper;
	}

	private ObjectDefinition _mockObjectDefinition() {
		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		ObjectFieldBag objectFieldBag = Mockito.mock(ObjectFieldBag.class);

		Mockito.when(
			objectDefinition.getClassName()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			objectDefinition.getObjectDefinitionId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Mockito.when(
			objectDefinition.getObjectFieldBag()
		).thenReturn(
			objectFieldBag
		);

		return objectDefinition;
	}

	private ObjectField _mockObjectField(
		String businessType, String dbType, String name) {

		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.compareBusinessType(Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> Objects.equals(
				businessType, invocationOnMock.getArgument(0))
		);

		Mockito.when(
			objectField.getBusinessType()
		).thenReturn(
			businessType
		);

		Mockito.when(
			objectField.getDBType()
		).thenReturn(
			dbType
		);

		Mockito.when(
			objectField.getIndexedLanguageId()
		).thenReturn(
			null
		);

		Mockito.when(
			objectField.getName()
		).thenReturn(
			name
		);

		Mockito.when(
			objectField.isIndexed()
		).thenReturn(
			true
		);

		Mockito.when(
			objectField.isIndexedAsKeyword()
		).thenReturn(
			false
		);

		Mockito.when(
			objectField.isLocalized()
		).thenReturn(
			false
		);

		return objectField;
	}

	private void _mockObjectFields(ObjectFieldBag objectFieldBag) {
		_mockObjectFields(
			objectFieldBag,
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING,
				RandomTestUtil.randomString()));
	}

	private void _mockObjectFields(
		ObjectFieldBag objectFieldBag, ObjectField... objectFields) {

		Mockito.when(
			objectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(objectFields)
		);
	}

	private SearchLocalizationHelper _mockSearchLocalizationHelper() {
		SearchLocalizationHelper searchLocalizationHelper = Mockito.mock(
			SearchLocalizationHelper.class);

		Mockito.when(
			searchLocalizationHelper.getLocalizedFieldNames(
				Mockito.any(String[].class), Mockito.any())
		).thenReturn(
			new String[] {
				Field.getLocalizedName(
					LocaleUtil.SPAIN, "nestedFieldArray.value"),
				Field.getLocalizedName(LocaleUtil.US, "nestedFieldArray.value")
			}
		);

		return searchLocalizationHelper;
	}

	private void _testContributeWithAssigneeObjectField() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE,
				ObjectFieldConstants.DB_TYPE_LONG,
				RandomTestUtil.randomString()));

		String token = RandomTestUtil.randomString();

		_assertAssigneeQueries(
			_getFilteredQueries(
				_contribute(
					_mockKeywordQueryContributorHelper(), token,
					objectDefinition)),
			token);

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAndSearch(true);

		_assertAssigneeQueries(
			_contribute(
				keywordQueryContributorHelper, token,
				_createObjectEntryKeywordQueryContributor(objectDefinition)),
			token);
	}

	private void _testContributeWithEntryClassPKKeywords() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createObjectEntryKeywordQueryContributor(objectDefinition);

		List<Query> entryClassPKQueries = _getEntryClassPKQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(), "alpha 123 beta 456",
				objectEntryKeywordQueryContributor));

		TermsQuery termsQuery = (TermsQuery)entryClassPKQueries.get(0);

		Assert.assertEquals(
			Arrays.asList("123", "456"), termsQuery.getValues());

		Assert.assertEquals(
			entryClassPKQueries.toString(), 1, entryClassPKQueries.size());

		entryClassPKQueries = _getEntryClassPKQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(), "alpha beta",
				objectEntryKeywordQueryContributor));

		Assert.assertEquals(
			entryClassPKQueries.toString(), 0, entryClassPKQueries.size());

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		entryClassPKQueries = _getEntryClassPKQueries(
			_contribute(
				keywordQueryContributorHelper, "alpha 123 beta 456",
				objectDefinition));

		termsQuery = (TermsQuery)entryClassPKQueries.get(0);

		Assert.assertEquals(
			Arrays.asList("123", "456"), termsQuery.getValues());

		Assert.assertEquals(
			entryClassPKQueries.toString(), 1, entryClassPKQueries.size());

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, "alpha 123 beta 456",
				objectEntryKeywordQueryContributor));
	}

	private void _testContributeWithFileExtension() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		_contribute(keywordQueryContributorHelper, "PDF", objectDefinition);

		BooleanQuery booleanQuery = Mockito.mock(BooleanQuery.class);

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createObjectEntryKeywordQueryContributor(objectDefinition);

		objectEntryKeywordQueryContributor.contribute(
			"PDF", booleanQuery, keywordQueryContributorHelper);

		Mockito.verify(
			booleanQuery, Mockito.never()
		).addTerm(
			Mockito.eq("extension"), Mockito.anyString(), Mockito.anyBoolean()
		);

		booleanQuery = Mockito.mock(BooleanQuery.class);

		objectEntryKeywordQueryContributor.contribute(
			"PDF", booleanQuery, _mockKeywordQueryContributorHelper());

		Mockito.verify(
			booleanQuery
		).addTerm(
			"extension", "pdf", false
		);

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAndSearch(true);

		booleanQuery = Mockito.mock(BooleanQuery.class);

		objectEntryKeywordQueryContributor.contribute(
			"PDF", booleanQuery, keywordQueryContributorHelper);

		Mockito.verify(
			booleanQuery
		).addTerm(
			"extension", "pdf", false
		);
	}

	private void _testContributeWithIncludeAttachments() throws Exception {
		ObjectDefinition alphaObjectDefinition = _mockObjectDefinition();
		ObjectDefinition betaObjectDefinition = _mockObjectDefinition();

		BooleanQuery modelBooleanQuery = _getModelBooleanQuery(
			_mockKeywordQueryContributorHelper(), RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition);

		Assert.assertNull(modelBooleanQuery.getPreBooleanFilter());

		List<BooleanClause<Query>> booleanClauses = modelBooleanQuery.clauses();

		Assert.assertEquals(
			Arrays.asList(BooleanClauseOccur.MUST, BooleanClauseOccur.MUST),
			TransformUtil.transform(
				booleanClauses, BooleanClause::getBooleanClauseOccur));

		BooleanClause<Query> booleanClause = booleanClauses.get(0);

		List<String> entryClassNames = Arrays.asList(
			alphaObjectDefinition.getClassName(),
			betaObjectDefinition.getClassName());

		Assert.assertEquals(
			entryClassNames,
			_getNestedValues(
				Field.ENTRY_CLASS_NAME, booleanClause.getClause()));

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setIncludeAttachments(true);

		modelBooleanQuery = _getModelBooleanQuery(
			keywordQueryContributorHelper, RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition);

		Assert.assertEquals(
			SetUtil.fromList(entryClassNames),
			_getEntryClassNames(modelBooleanQuery));
		Assert.assertEquals(
			Collections.emptyList(),
			_getNestedValues(Field.ENTRY_CLASS_NAME, modelBooleanQuery));

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		searchContext = keywordQueryContributorHelper.getSearchContext();

		searchContext.setIncludeDiscussions(true);

		modelBooleanQuery = _getModelBooleanQuery(
			keywordQueryContributorHelper, RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition);

		Assert.assertEquals(
			SetUtil.fromList(entryClassNames),
			_getEntryClassNames(modelBooleanQuery));
		Assert.assertEquals(
			Collections.emptyList(),
			_getNestedValues(Field.ENTRY_CLASS_NAME, modelBooleanQuery));
	}

	private void _testContributeWithInnerHits() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();
		String keywords = RandomTestUtil.randomString();

		List<String> innerHitsNames = _getInnerHitsNames(
			_getFilteredQueries(
				_contribute(
					keywordQueryContributorHelper, keywords,
					objectDefinition)));

		Assert.assertFalse(innerHitsNames.isEmpty());

		Assert.assertEquals(
			innerHitsNames,
			_getInnerHitsNames(
				_getFilteredQueries(
					_contribute(
						keywordQueryContributorHelper, keywords,
						objectDefinition))));
	}

	private void _testContributeWithLocalizedObjectEntryTitle()
		throws Exception {

		ObjectDefinition objectDefinition = _mockObjectDefinition();

		Mockito.when(
			objectDefinition.getDefaultLanguageId()
		).thenReturn(
			"es_ES"
		);

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		ObjectField titleObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		Mockito.when(
			titleObjectField.isLocalized()
		).thenReturn(
			true
		);

		Mockito.when(
			objectFieldBag.getObjectField(Mockito.anyLong())
		).thenReturn(
			titleObjectField
		);

		Set<String> matchQueryFields = _getMatchQueryFields(
			_getFilteredQueries(
				_contribute(
					_mockKeywordQueryContributorHelper(), "alpha beta",
					objectDefinition)));

		Assert.assertTrue(matchQueryFields.contains("objectEntryTitle_es_ES"));

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		_contribute(
			keywordQueryContributorHelper, "alpha beta", objectDefinition);

		BooleanQuery booleanQuery = Mockito.mock(BooleanQuery.class);

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createObjectEntryKeywordQueryContributor(objectDefinition);

		objectEntryKeywordQueryContributor.contribute(
			"alpha beta", booleanQuery, keywordQueryContributorHelper);

		Mockito.verify(
			booleanQuery, Mockito.never()
		).addTerm(
			Mockito.anyString(), Mockito.anyString(), Mockito.anyBoolean()
		);

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAndSearch(true);

		ArgumentCaptor<Query> argumentCaptor = ArgumentCaptor.forClass(
			Query.class);

		booleanQuery = _mockBooleanQuery(argumentCaptor);

		objectEntryKeywordQueryContributor.contribute(
			"alpha beta", booleanQuery, keywordQueryContributorHelper);

		Assert.assertEquals(
			Arrays.asList("alpha*", "beta*"),
			_getObjectEntryTitleWildcardValues(argumentCaptor.getAllValues()));

		Mockito.verify(
			booleanQuery
		).addTerm(
			"objectEntryTitle", "alpha beta", false
		);

		Mockito.verify(
			booleanQuery
		).addTerm(
			"objectEntryTitle_en_US", "alpha beta", false
		);

		Mockito.verify(
			booleanQuery
		).addTerm(
			"objectEntryTitle_es_ES", "alpha beta", false
		);
	}

	private void _testContributeWithLocalizedObjectFields() throws Exception {
		ObjectDefinition alphaObjectDefinition = _mockObjectDefinition();

		Mockito.when(
			alphaObjectDefinition.getDefaultLanguageId()
		).thenReturn(
			"de_DE"
		);

		ObjectField alphaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		Mockito.when(
			alphaObjectField.isLocalized()
		).thenReturn(
			true
		);

		_mockObjectFields(
			alphaObjectDefinition.getObjectFieldBag(), alphaObjectField);

		ObjectDefinition betaObjectDefinition = _mockObjectDefinition();

		Mockito.when(
			betaObjectDefinition.getDefaultLanguageId()
		).thenReturn(
			"fr_FR"
		);

		ObjectField betaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		Mockito.when(
			betaObjectField.isLocalized()
		).thenReturn(
			true
		);

		_mockObjectFields(
			betaObjectDefinition.getObjectFieldBag(), betaObjectField);

		Map<Set<String>, Set<String>> matchQueryFieldsMap = new HashMap<>();

		for (Query query :
				_contribute(
					_mockKeywordQueryContributorHelper(),
					RandomTestUtil.randomString(), alphaObjectDefinition,
					betaObjectDefinition)) {

			Set<String> entryClassNames = _getEntryClassNames(query);

			if (entryClassNames.isEmpty()) {
				continue;
			}

			matchQueryFieldsMap.put(
				entryClassNames,
				_getMatchQueryFields(
					_getFilteredQueries(Collections.singletonList(query))));
		}

		Assert.assertEquals(
			HashMapBuilder.<Set<String>, Set<String>>put(
				Collections.singleton(alphaObjectDefinition.getClassName()),
				SetUtil.fromArray(
					"nestedFieldArray.value_de_DE",
					"nestedFieldArray.value_en_US")
			).put(
				Collections.singleton(betaObjectDefinition.getClassName()),
				SetUtil.fromArray(
					"nestedFieldArray.value_en_US",
					"nestedFieldArray.value_fr_FR")
			).build(),
			matchQueryFieldsMap);
	}

	private void _testContributeWithLuceneSyntax() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();
		String keywords = RandomTestUtil.randomString();

		_contribute(keywordQueryContributorHelper, keywords, objectDefinition);

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAttribute(
			SearchContextAttributes.ATTRIBUTE_KEY_LUCENE_SYNTAX, Boolean.TRUE);

		Assert.assertEquals(
			1,
			_countNestedQueries(
				_contribute(
					keywordQueryContributorHelper, keywords,
					_createObjectEntryKeywordQueryContributor(
						objectDefinition))));
	}

	private void _testContributeWithMultipleObjectDefinitions()
		throws Exception {

		ObjectDefinition[] objectDefinitions = new ObjectDefinition[20];

		for (int i = 0; i < objectDefinitions.length; i++) {
			objectDefinitions[i] = _mockObjectDefinition();

			_mockObjectFields(
				objectDefinitions[i].getObjectFieldBag(),
				_mockObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER,
					ObjectFieldConstants.DB_TYPE_LONG,
					RandomTestUtil.randomString()),
				_mockObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING,
					RandomTestUtil.randomString()));
		}

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), "alpha 123",
			objectDefinitions);

		List<Query> filteredQueries = _getFilteredQueries(queries);

		Assert.assertEquals(
			queries.toString(), 2, _countNestedQueries(filteredQueries));

		List<Query> singleObjectDefinitionQueries = _contribute(
			_mockKeywordQueryContributorHelper(), "alpha 123",
			objectDefinitions[0]);

		Assert.assertEquals(
			singleObjectDefinitionQueries.toString(), queries.size(),
			singleObjectDefinitionQueries.size());

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		_contribute(
			keywordQueryContributorHelper, "alpha 123", objectDefinitions);

		Assert.assertEquals(
			0,
			_countNestedQueries(
				_contribute(
					keywordQueryContributorHelper, "alpha 123",
					_createObjectEntryKeywordQueryContributor(
						objectDefinitions[0]))));
	}

	private void _testContributeWithMultipleTextObjectFields()
		throws Exception {

		ObjectDefinition objectDefinition = _mockObjectDefinition();

		Mockito.when(
			objectDefinition.getDefaultLanguageId()
		).thenReturn(
			"en_US"
		);

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING, "alpha"),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING, "beta"));

		List<Query> queries = _getFilteredQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(),
				RandomTestUtil.randomString(), objectDefinition));

		Assert.assertEquals(1, _countNestedQueries(queries));
		Assert.assertEquals(
			Arrays.asList("alpha", "beta"),
			_getNestedValues("nestedFieldArray.fieldName", queries));

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAndSearch(true);

		queries = _contribute(
			keywordQueryContributorHelper, RandomTestUtil.randomString(),
			_createObjectEntryKeywordQueryContributor(objectDefinition));

		Assert.assertEquals(1, _countNestedQueries(queries));
		Assert.assertEquals(
			Arrays.asList("alpha", "beta"),
			_getNestedValues("nestedFieldArray.fieldName", queries));
	}

	private void _testContributeWithNestedIndexedObjectField()
		throws Exception {

		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		List<Query> queries = _getFilteredQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(),
				RandomTestUtil.randomString(), objectDefinition));

		Assert.assertEquals(1, _countNestedQueries(queries));

		objectDefinition = _mockObjectDefinition();

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_INTEGER,
				ObjectFieldConstants.DB_TYPE_INTEGER,
				RandomTestUtil.randomString()));

		for (Query query :
				_contribute(
					_mockKeywordQueryContributorHelper(), "alpha",
					objectDefinition)) {

			Assert.assertEquals(
				Collections.emptySet(), _getEntryClassNames(query));
		}
	}

	private void _testContributeWithNonlocalizedField() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		Mockito.when(
			objectDefinition.getDefaultLanguageId()
		).thenReturn(
			"en_US"
		);

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		Set<String> matchQueryFields = _getMatchQueryFields(
			_getFilteredQueries(
				_contribute(
					_mockKeywordQueryContributorHelper(LocaleUtil.SPAIN),
					RandomTestUtil.randomString(), objectDefinition)));

		String spainLocalizedFieldName = Field.getLocalizedName(
			LocaleUtil.SPAIN, "nestedFieldArray.value");

		Assert.assertTrue(matchQueryFields.contains(spainLocalizedFieldName));

		String usLocalizedFieldName = Field.getLocalizedName(
			LocaleUtil.US, "nestedFieldArray.value");

		Assert.assertTrue(matchQueryFields.contains(usLocalizedFieldName));

		Assert.assertFalse(
			matchQueryFields.contains("nestedFieldArray.value_text"));
	}

	private void _testContributeWithObjectEntryTitle() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), "alpha beta",
			objectDefinition);

		Assert.assertEquals(
			SetUtil.fromArray(
				"extension", "objectEntryTitle", "objectEntryTitle_en_US"),
			_getMatchQueryFields(queries));
		Assert.assertEquals(
			Arrays.asList("alpha*", "beta*"),
			_getObjectEntryTitleWildcardValues(queries));

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		_contribute(
			keywordQueryContributorHelper, "alpha beta", objectDefinition);

		ArgumentCaptor<Query> argumentCaptor = ArgumentCaptor.forClass(
			Query.class);

		BooleanQuery booleanQuery = _mockBooleanQuery(argumentCaptor);

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createObjectEntryKeywordQueryContributor(objectDefinition);

		objectEntryKeywordQueryContributor.contribute(
			"alpha beta", booleanQuery, keywordQueryContributorHelper);

		Assert.assertEquals(
			Collections.emptyList(),
			_getObjectEntryTitleWildcardValues(argumentCaptor.getAllValues()));

		Mockito.verify(
			booleanQuery, Mockito.never()
		).addTerm(
			Mockito.anyString(), Mockito.anyString(), Mockito.anyBoolean()
		);

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAndSearch(true);

		argumentCaptor = ArgumentCaptor.forClass(Query.class);

		booleanQuery = _mockBooleanQuery(argumentCaptor);

		objectEntryKeywordQueryContributor.contribute(
			"alpha beta", booleanQuery, keywordQueryContributorHelper);

		Assert.assertEquals(
			Arrays.asList("alpha*", "beta*"),
			_getObjectEntryTitleWildcardValues(argumentCaptor.getAllValues()));

		Mockito.verify(
			booleanQuery
		).addTerm(
			"objectEntryTitle", "alpha beta", false
		);

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, "alpha beta", objectDefinition));
	}

	private void _testContributeWithObjectFieldsGroups() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT,
				ObjectFieldConstants.DB_TYPE_CLOB,
				RandomTestUtil.randomString()),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING,
				RandomTestUtil.randomString()));

		Assert.assertEquals(
			1,
			_countNestedQueries(
				_getFilteredQueries(
					_contribute(
						_mockKeywordQueryContributorHelper(),
						RandomTestUtil.randomString(), objectDefinition))));

		objectDefinition = _mockObjectDefinition();

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE,
				ObjectFieldConstants.DB_TYPE_LONG,
				RandomTestUtil.randomString()),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_INTEGER,
				ObjectFieldConstants.DB_TYPE_INTEGER,
				RandomTestUtil.randomString()),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER,
				ObjectFieldConstants.DB_TYPE_LONG,
				RandomTestUtil.randomString()));

		Assert.assertEquals(
			3,
			_countNestedQueries(
				_getFilteredQueries(
					_contribute(
						_mockKeywordQueryContributorHelper(), "123",
						objectDefinition))));
	}

	private void _testContributeWithQuotedKeywords() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		ObjectField keywordObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		Mockito.when(
			keywordObjectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		ObjectField textObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(), keywordObjectField,
			textObjectField);

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), "alpha beta",
			objectDefinition);

		Assert.assertEquals(
			Arrays.asList("alpha*", "beta*"),
			_getObjectEntryTitleWildcardValues(queries));

		queries = _contribute(
			_mockKeywordQueryContributorHelper(), "\"alpha beta\"",
			objectDefinition);

		Assert.assertEquals(
			Collections.emptyList(),
			_getObjectEntryTitleWildcardValues(queries));

		List<Query> filteredQueries = _getFilteredQueries(queries);

		Assert.assertEquals(2, _countNestedQueries(filteredQueries));
		Assert.assertEquals(
			Collections.singletonList("\"alpha beta\""),
			_getNestedValues(
				"nestedFieldArray.value_keyword", filteredQueries));

		ArgumentCaptor<Query> argumentCaptor = ArgumentCaptor.forClass(
			Query.class);

		BooleanQuery booleanQuery = _mockBooleanQuery(argumentCaptor);

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createObjectEntryKeywordQueryContributor(objectDefinition);

		objectEntryKeywordQueryContributor.contribute(
			"\"alpha beta\"", booleanQuery,
			_mockKeywordQueryContributorHelper());

		queries = argumentCaptor.getAllValues();

		Assert.assertEquals(2, _countNestedQueries(queries));
		Assert.assertEquals(
			Collections.singletonList("\"alpha beta\""),
			_getNestedValues("nestedFieldArray.value_keyword", queries));
		Assert.assertEquals(
			Collections.emptyList(),
			_getObjectEntryTitleWildcardValues(queries));

		Mockito.verify(
			booleanQuery
		).addTerm(
			"objectEntryTitle", "\"alpha beta\"", false
		);
	}

	private void _testContributeWithSameObjectFieldNames() throws Exception {
		ObjectDefinition alphaObjectDefinition = _mockObjectDefinition();

		ObjectField keywordStatusObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "status");

		Mockito.when(
			keywordStatusObjectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		_mockObjectFields(
			alphaObjectDefinition.getObjectFieldBag(),
			keywordStatusObjectField);

		ObjectDefinition betaObjectDefinition = _mockObjectDefinition();

		ObjectField booleanStatusObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN,
			ObjectFieldConstants.DB_TYPE_BOOLEAN, "status");

		ObjectField codeObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "code");

		Mockito.when(
			codeObjectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		_mockObjectFields(
			betaObjectDefinition.getObjectFieldBag(), booleanStatusObjectField,
			codeObjectField);

		ObjectDefinition gammaObjectDefinition = _mockObjectDefinition();

		_mockObjectFields(
			gammaObjectDefinition.getObjectFieldBag(), booleanStatusObjectField,
			codeObjectField);

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition, gammaObjectDefinition);

		Map<Set<String>, List<String>> fieldNamesMap = new HashMap<>();

		for (Query query : queries) {
			List<String> fieldNames = _getNestedValues(
				"nestedFieldArray.fieldName", query);

			if (fieldNames.isEmpty()) {
				continue;
			}

			fieldNamesMap.put(_getEntryClassNames(query), fieldNames);
		}

		Assert.assertEquals(
			HashMapBuilder.<Set<String>, List<String>>put(
				Collections.singleton(alphaObjectDefinition.getClassName()),
				Collections.singletonList("status")
			).put(
				SetUtil.fromArray(
					betaObjectDefinition.getClassName(),
					gammaObjectDefinition.getClassName()),
				Collections.singletonList("code")
			).build(),
			fieldNamesMap);

		List<String> innerHitsNames = _getInnerHitsNames(
			_getFilteredQueries(queries));

		Set<String> innerHitsNamesSet = SetUtil.fromList(innerHitsNames);

		Assert.assertEquals(
			innerHitsNames.toString(), 2, innerHitsNamesSet.size());
	}

	private void _testContributeWithSearchByObjectView() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		ObjectField alphaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "alpha");

		_mockObjectFields(
			objectDefinition.getObjectFieldBag(), alphaObjectField,
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING,
				RandomTestUtil.randomString()));

		String keywords = RandomTestUtil.randomString();

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), keywords, objectDefinition);

		Assert.assertFalse(queries.isEmpty());

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAttribute("searchByObjectView", Boolean.TRUE);

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, keywords, objectDefinition));

		ObjectViewLocalService objectViewLocalService = Mockito.mock(
			ObjectViewLocalService.class);

		ObjectView objectView = Mockito.mock(ObjectView.class);

		ObjectViewColumn objectViewColumn = Mockito.mock(
			ObjectViewColumn.class);

		Mockito.when(
			objectViewColumn.getObjectFieldName()
		).thenReturn(
			"alpha"
		);

		long objectDefinitionId = objectDefinition.getObjectDefinitionId();

		Mockito.when(
			objectView.getObjectDefinitionId()
		).thenReturn(
			objectDefinitionId
		);

		Mockito.when(
			objectView.getObjectViewColumns()
		).thenReturn(
			Collections.singletonList(objectViewColumn)
		);

		Mockito.when(
			objectViewLocalService.fetchDefaultObjectView(objectDefinitionId)
		).thenReturn(
			objectView
		);

		ObjectFieldLocalService objectFieldLocalService = Mockito.mock(
			ObjectFieldLocalService.class);

		Mockito.when(
			objectFieldLocalService.fetchObjectField(
				objectDefinitionId, "alpha")
		).thenReturn(
			alphaObjectField
		);

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			new ObjectEntryKeywordQueryContributor(
				objectDefinition, objectFieldLocalService,
				objectViewLocalService, _mockSearchLocalizationHelper());

		Assert.assertEquals(
			Collections.singletonList("alpha"),
			_getNestedValues(
				"nestedFieldArray.fieldName",
				_contribute(
					keywordQueryContributorHelper, keywords,
					objectEntryKeywordQueryContributor)));

		BooleanQuery booleanQuery = _mockBooleanQuery(
			ArgumentCaptor.forClass(Query.class));

		String quotedKeywords = StringPool.QUOTE + keywords + StringPool.QUOTE;

		objectEntryKeywordQueryContributor.contribute(
			quotedKeywords, booleanQuery, keywordQueryContributorHelper);

		Mockito.verify(
			booleanQuery
		).addTerm(
			"objectEntryTitle", quotedKeywords, false
		);
	}

	private void _testContributeWithoutObjectDefinitions() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createSharedObjectEntryKeywordQueryContributor(objectDefinition);

		List<Query> queries = _contribute(
			keywordQueryContributorHelper, RandomTestUtil.randomString(),
			objectEntryKeywordQueryContributor);

		Assert.assertFalse(queries.isEmpty());

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		SearchRequest searchRequest = (SearchRequest)searchContext.getAttribute(
			"search.request");

		searchRequest.setModelIndexerClassNames(RandomTestUtil.randomString());

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, RandomTestUtil.randomString(),
				objectEntryKeywordQueryContributor));

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		searchContext = keywordQueryContributorHelper.getSearchContext();

		searchContext.setEntryClassNames(
			new String[] {RandomTestUtil.randomString()});

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, RandomTestUtil.randomString(),
				objectEntryKeywordQueryContributor));
	}

	private void _testContributeWithoutSearchRequest() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		String keywords = RandomTestUtil.randomString();

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), keywords, objectDefinition);

		Assert.assertFalse(queries.isEmpty());

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setAttribute("search.request", null);

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, keywords, objectDefinition));

		searchContext.setAttribute(
			"search.request", new SearchRequest(searchContext));

		Assert.assertEquals(
			Collections.emptyList(),
			_contribute(
				keywordQueryContributorHelper, keywords, objectDefinition));

		Assert.assertEquals(
			1,
			_countNestedQueries(
				_contribute(
					keywordQueryContributorHelper, keywords,
					_createObjectEntryKeywordQueryContributor(
						objectDefinition))));
	}

	private Snapshot<FieldQueryFactory> _fieldQueryFactorySnapshot;

}
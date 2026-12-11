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
		_testContributeWithCollidingObjectFieldNames();
		_testContributeWithEntryClassPKKeywords();
		_testContributeWithExtension();
		_testContributeWithIncludeAttachments();
		_testContributeWithLocalizedObjectEntryTitle();
		_testContributeWithLuceneSyntax();
		_testContributeWithMultipleObjectDefinitions();
		_testContributeWithMultipleTextObjectFields();
		_testContributeWithNestedIndexedObjectField();
		_testContributeWithNonlocalizedField();
		_testContributeWithNonobjectModels();
		_testContributeWithObjectEntryTitle();
		_testContributeWithQuotedKeywords();
		_testContributeWithSearchByObjectView();
		_testContributeWithoutSearchRequest();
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

	private void _collectMatchQueryFields(
		Set<String> matchQueryFields, Query query) {

		if (query instanceof MatchQuery) {
			MatchQuery matchQuery = (MatchQuery)query;

			matchQueryFields.add(matchQuery.getField());
		}
		else if (query instanceof BooleanQuery) {
			BooleanQuery booleanQuery = (BooleanQuery)query;

			for (BooleanClause<Query> booleanClause : booleanQuery.clauses()) {
				_collectMatchQueryFields(
					matchQueryFields, booleanClause.getClause());
			}
		}
	}

	private List<Query> _contribute(
			KeywordQueryContributorHelper keywordQueryContributorHelper,
			String keywords, ObjectDefinition... objectDefinitions)
		throws Exception {

		BooleanQuery sharedBooleanQuery = _getSharedBooleanQuery(
			keywordQueryContributorHelper, keywords, objectDefinitions);

		if (sharedBooleanQuery == null) {
			return Collections.emptyList();
		}

		List<BooleanClause<Query>> booleanClauses =
			sharedBooleanQuery.clauses();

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
			searchableAssetClassNamesProvider, _mockSearchLocalizationHelper(),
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

	private List<Query> _getObjectFieldQueries(List<Query> queries) {
		List<Query> objectFieldQueries = new ArrayList<>();

		for (Query query : queries) {
			Set<String> entryClassNames = _getEntryClassNames(query);

			if (entryClassNames.isEmpty()) {
				continue;
			}

			BooleanQuery booleanQuery = (BooleanQuery)query;

			for (BooleanClause<Query> booleanClause : booleanQuery.clauses()) {
				objectFieldQueries.add(booleanClause.getClause());
			}
		}

		return objectFieldQueries;
	}

	private BooleanQuery _getSharedBooleanQuery(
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

	private TermsQuery _getTermsQuery(List<Query> queries) {
		for (Query query : queries) {
			if (!(query instanceof NestedQuery)) {
				continue;
			}

			NestedQuery nestedQuery = (NestedQuery)query;

			TermsQuery termsQuery = _getTermsQuery(nestedQuery.getQuery());

			if (termsQuery != null) {
				return termsQuery;
			}
		}

		return null;
	}

	private TermsQuery _getTermsQuery(Query query) {
		if (query instanceof TermsQuery) {
			return (TermsQuery)query;
		}

		if (query instanceof BooleanQuery) {
			BooleanQuery booleanQuery = (BooleanQuery)query;

			for (BooleanClause<Query> booleanClause : booleanQuery.clauses()) {
				TermsQuery termsQuery = _getTermsQuery(
					booleanClause.getClause());

				if (termsQuery != null) {
					return termsQuery;
				}
			}
		}

		return null;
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
		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		Mockito.when(
			objectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(objectField)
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

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		ObjectField assigneeObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE,
			ObjectFieldConstants.DB_TYPE_LONG, RandomTestUtil.randomString());

		Mockito.when(
			objectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(assigneeObjectField)
		);

		String token = RandomTestUtil.randomString();

		List<Query> queries = _getObjectFieldQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(), token, objectDefinition));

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

		Assert.assertNotNull(matchQuery);
		Assert.assertEquals(
			"nestedFieldArray.value_text", matchQuery.getField());
		Assert.assertEquals(token, matchQuery.getValue());
	}

	private void _testContributeWithCollidingObjectFieldNames()
		throws Exception {

		ObjectDefinition alphaObjectDefinition = _mockObjectDefinition();

		ObjectFieldBag alphaObjectFieldBag =
			alphaObjectDefinition.getObjectFieldBag();

		ObjectField alphaStatusObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "status");

		Mockito.when(
			alphaStatusObjectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		Mockito.when(
			alphaObjectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(alphaStatusObjectField)
		);

		ObjectDefinition betaObjectDefinition = _mockObjectDefinition();

		ObjectFieldBag betaObjectFieldBag =
			betaObjectDefinition.getObjectFieldBag();

		ObjectField betaCodeObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "code");

		Mockito.when(
			betaCodeObjectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		ObjectField betaStatusObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN,
			ObjectFieldConstants.DB_TYPE_BOOLEAN, "status");

		Mockito.when(
			betaObjectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(betaCodeObjectField, betaStatusObjectField)
		);

		ObjectDefinition gammaObjectDefinition = _mockObjectDefinition();

		ObjectFieldBag gammaObjectFieldBag =
			gammaObjectDefinition.getObjectFieldBag();

		ObjectField gammaCodeObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "code");

		Mockito.when(
			gammaCodeObjectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		ObjectField gammaStatusObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN,
			ObjectFieldConstants.DB_TYPE_BOOLEAN, "status");

		Mockito.when(
			gammaObjectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(gammaCodeObjectField, gammaStatusObjectField)
		);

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
			_getObjectFieldQueries(queries));

		Set<String> uniqueInnerHitsNames = SetUtil.fromList(innerHitsNames);

		Assert.assertEquals(
			innerHitsNames.toString(), 2, uniqueInnerHitsNames.size());
	}

	private void _testContributeWithEntryClassPKKeywords() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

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

	private void _testContributeWithExtension() throws Exception {
		ObjectDefinition alphaObjectDefinition = _mockObjectDefinition();

		_mockObjectFields(alphaObjectDefinition.getObjectFieldBag());

		ObjectDefinition betaObjectDefinition = _mockObjectDefinition();

		_mockObjectFields(betaObjectDefinition.getObjectFieldBag());

		Set<String> matchQueryFields = new HashSet<>();

		for (Query query :
				_contribute(
					_mockKeywordQueryContributorHelper(), "PDF",
					alphaObjectDefinition, betaObjectDefinition)) {

			if (!(query instanceof MatchQuery)) {
				continue;
			}

			MatchQuery matchQuery = (MatchQuery)query;

			matchQueryFields.add(matchQuery.getField());
		}

		Assert.assertTrue(matchQueryFields.contains("extension"));

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		_contribute(
			keywordQueryContributorHelper, "PDF", alphaObjectDefinition);

		BooleanQuery booleanQuery = Mockito.mock(BooleanQuery.class);

		ObjectEntryKeywordQueryContributor objectEntryKeywordQueryContributor =
			_createObjectEntryKeywordQueryContributor(alphaObjectDefinition);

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

		_mockObjectFields(alphaObjectDefinition.getObjectFieldBag());

		ObjectDefinition betaObjectDefinition = _mockObjectDefinition();

		_mockObjectFields(betaObjectDefinition.getObjectFieldBag());

		BooleanQuery sharedBooleanQuery = _getSharedBooleanQuery(
			_mockKeywordQueryContributorHelper(), RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition);

		Assert.assertNull(sharedBooleanQuery.getPreBooleanFilter());

		List<BooleanClause<Query>> booleanClauses =
			sharedBooleanQuery.clauses();

		Assert.assertEquals(
			Arrays.asList(BooleanClauseOccur.MUST, BooleanClauseOccur.MUST),
			TransformUtil.transform(
				booleanClauses, BooleanClause::getBooleanClauseOccur));

		BooleanClause<Query> booleanClause = booleanClauses.get(0);

		BooleanQuery entryClassNamesBooleanQuery =
			(BooleanQuery)booleanClause.getClause();

		List<String> entryClassNames = Arrays.asList(
			alphaObjectDefinition.getClassName(),
			betaObjectDefinition.getClassName());

		Assert.assertEquals(
			entryClassNames,
			TransformUtil.transform(
				entryClassNamesBooleanQuery.clauses(),
				entryClassNameBooleanClause -> {
					List<String> values = _getValues(
						Field.ENTRY_CLASS_NAME,
						entryClassNameBooleanClause.getClause());

					return values.get(0);
				}));

		KeywordQueryContributorHelper keywordQueryContributorHelper =
			_mockKeywordQueryContributorHelper();

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		searchContext.setIncludeAttachments(true);

		sharedBooleanQuery = _getSharedBooleanQuery(
			keywordQueryContributorHelper, RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition);

		Assert.assertEquals(
			SetUtil.fromList(entryClassNames),
			_getEntryClassNames(sharedBooleanQuery));

		Assert.assertEquals(
			Collections.singletonList(BooleanClauseOccur.MUST),
			TransformUtil.transform(
				sharedBooleanQuery.clauses(),
				BooleanClause::getBooleanClauseOccur));

		keywordQueryContributorHelper = _mockKeywordQueryContributorHelper();

		searchContext = keywordQueryContributorHelper.getSearchContext();

		searchContext.setIncludeDiscussions(true);

		sharedBooleanQuery = _getSharedBooleanQuery(
			keywordQueryContributorHelper, RandomTestUtil.randomString(),
			alphaObjectDefinition, betaObjectDefinition);

		Assert.assertEquals(
			SetUtil.fromList(entryClassNames),
			_getEntryClassNames(sharedBooleanQuery));

		Assert.assertEquals(
			Collections.singletonList(BooleanClauseOccur.MUST),
			TransformUtil.transform(
				sharedBooleanQuery.clauses(),
				BooleanClause::getBooleanClauseOccur));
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

		_mockObjectFields(objectFieldBag);

		Set<String> matchQueryFields = new HashSet<>();

		for (Query query :
				_getObjectFieldQueries(
					_contribute(
						_mockKeywordQueryContributorHelper(), "alpha beta",
						objectDefinition))) {

			_collectMatchQueryFields(matchQueryFields, query);
		}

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

			ObjectFieldBag objectFieldBag =
				objectDefinitions[i].getObjectFieldBag();

			ObjectField longObjectField = _mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_INTEGER,
				ObjectFieldConstants.DB_TYPE_LONG,
				RandomTestUtil.randomString());
			ObjectField textObjectField = _mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING,
				RandomTestUtil.randomString());

			Mockito.when(
				objectFieldBag.getNestedIndexedObjectFields()
			).thenReturn(
				Arrays.asList(longObjectField, textObjectField)
			);
		}

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), "alpha 123",
			objectDefinitions);

		List<Query> objectFieldQueries = _getObjectFieldQueries(queries);

		Assert.assertEquals(
			queries.toString(), 2, _countNestedQueries(objectFieldQueries));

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

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		ObjectField alphaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "alpha");
		ObjectField betaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "beta");

		Mockito.when(
			objectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(alphaObjectField, betaObjectField)
		);

		List<Query> queries = _getObjectFieldQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(),
				RandomTestUtil.randomString(), objectDefinition));

		Assert.assertEquals(1, _countNestedQueries(queries));

		TermsQuery termsQuery = _getTermsQuery(queries);

		Assert.assertEquals(
			"nestedFieldArray.fieldName", termsQuery.getField());
		Assert.assertEquals(
			Arrays.asList("alpha", "beta"), termsQuery.getValues());
	}

	private void _testContributeWithNestedIndexedObjectField()
		throws Exception {

		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		List<Query> queries = _getObjectFieldQueries(
			_contribute(
				_mockKeywordQueryContributorHelper(),
				RandomTestUtil.randomString(), objectDefinition));

		Assert.assertEquals(1, _countNestedQueries(queries));
	}

	private void _testContributeWithNonlocalizedField() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		Mockito.when(
			objectDefinition.getDefaultLanguageId()
		).thenReturn(
			"en_US"
		);

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		Set<String> matchQueryFields = new HashSet<>();

		for (Query query :
				_getObjectFieldQueries(
					_contribute(
						_mockKeywordQueryContributorHelper(LocaleUtil.SPAIN),
						RandomTestUtil.randomString(), objectDefinition))) {

			if (!(query instanceof NestedQuery)) {
				continue;
			}

			NestedQuery nestedQuery = (NestedQuery)query;

			_collectMatchQueryFields(matchQueryFields, nestedQuery.getQuery());
		}

		String spainLocalizedFieldName = Field.getLocalizedName(
			LocaleUtil.SPAIN, "nestedFieldArray.value");

		Assert.assertTrue(matchQueryFields.contains(spainLocalizedFieldName));

		String usLocalizedFieldName = Field.getLocalizedName(
			LocaleUtil.US, "nestedFieldArray.value");

		Assert.assertTrue(matchQueryFields.contains(usLocalizedFieldName));

		Assert.assertFalse(
			matchQueryFields.contains("nestedFieldArray.value_text"));
	}

	private void _testContributeWithNonobjectModels() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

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

	private void _testContributeWithObjectEntryTitle() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		_mockObjectFields(objectDefinition.getObjectFieldBag());

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), "alpha beta",
			objectDefinition);

		Assert.assertEquals(
			Arrays.asList("alpha*", "beta*"),
			_getObjectEntryTitleWildcardValues(queries));

		Set<String> matchQueryFields = new HashSet<>();

		for (Query query : queries) {
			if (!(query instanceof MatchQuery)) {
				continue;
			}

			MatchQuery matchQuery = (MatchQuery)query;

			matchQueryFields.add(matchQuery.getField());
		}

		Assert.assertEquals(
			SetUtil.fromArray(
				"extension", "objectEntryTitle", "objectEntryTitle_en_US"),
			matchQueryFields);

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

	private void _testContributeWithQuotedKeywords() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, RandomTestUtil.randomString());

		Mockito.when(
			objectField.isIndexedAsKeyword()
		).thenReturn(
			true
		);

		Mockito.when(
			objectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(objectField)
		);

		List<Query> queries = _contribute(
			_mockKeywordQueryContributorHelper(), "\"alpha beta\"",
			objectDefinition);

		Assert.assertEquals(
			Collections.emptyList(),
			_getObjectEntryTitleWildcardValues(queries));

		List<String> values = new ArrayList<>();

		for (Query query : _getObjectFieldQueries(queries)) {
			values.addAll(
				_getNestedValues("nestedFieldArray.value_keyword", query));
		}

		Assert.assertEquals(
			Collections.singletonList("\"alpha beta\""), values);
	}

	private void _testContributeWithSearchByObjectView() throws Exception {
		ObjectDefinition objectDefinition = _mockObjectDefinition();

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		ObjectField alphaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "alpha");
		ObjectField betaObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, "beta");

		Mockito.when(
			objectFieldBag.getNestedIndexedObjectFields()
		).thenReturn(
			Arrays.asList(alphaObjectField, betaObjectField)
		);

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

		List<String> fieldNames = new ArrayList<>();

		for (Query query :
				_contribute(
					keywordQueryContributorHelper, keywords,
					new ObjectEntryKeywordQueryContributor(
						objectDefinition, objectFieldLocalService,
						objectViewLocalService,
						_mockSearchLocalizationHelper()))) {

			fieldNames.addAll(
				_getNestedValues("nestedFieldArray.fieldName", query));
		}

		Assert.assertEquals(Collections.singletonList("alpha"), fieldNames);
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
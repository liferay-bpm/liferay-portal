/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	API,
	SidePanelContent,
	stringUtils,
} from '@liferay/object-js-components-web';
import {OrderableTable} from 'frontend-js-components-web';
import React, {useEffect, useState} from 'react';

import {getObjectFieldBusinessTypeLabel} from '../../utils/getObjectFieldBusinessTypeLabel';
import FDSSourceDataRenderer from '../FDSPropsTransformer/FDSSourceDataRenderer';

import './ArrangeOrder.scss';

interface Row {
	id: string;
	label: string;
	system: boolean;
	type: string;
}

function SourceCell({item}: {item: Row}) {
	return <FDSSourceDataRenderer itemData={item} />;
}

export default function ArrangeOrder({
	objectDefinitionExternalReferenceCode,
}: {
	objectDefinitionExternalReferenceCode: string;
}) {
	const [objectDefinition, setObjectDefinition] =
		useState<ObjectDefinition | null>(null);

	useEffect(() => {
		API.getObjectDefinitionByExternalReferenceCode(
			objectDefinitionExternalReferenceCode
		).then(setObjectDefinition);
	}, [objectDefinitionExternalReferenceCode]);

	if (!objectDefinition) {
		return null;
	}

	const getLabel = ({
		label,
		name,
	}: {
		label: LocalizedValue<string>;
		name: string;
	}) =>
		stringUtils.getLocalizableLabel({
			fallbackLabel: name,
			fallbackLanguageId: objectDefinition.defaultLanguageId,
			labels: label,
		});

	const rows: Row[] = [
		...objectDefinition.objectFields.map((objectField) => ({
			id: `objectField#${objectField.id}`,
			label: getLabel(objectField),
			system: objectField.system ?? false,
			type: getObjectFieldBusinessTypeLabel(objectField.businessType),
		})),
		...objectDefinition.objectRelationships.map((objectRelationship) => ({
			id: `objectRelationship#${objectRelationship.id}`,
			label: getLabel(objectRelationship),
			system: objectRelationship.system ?? false,
			type: Liferay.Language.get('relationship'),
		})),
	];

	return (
		<SidePanelContent
			readOnly
			title={Liferay.Language.get('arrange-fields-and-relationships')}
		>
			<div className="lfr-object__arrange-order">
				<p className="lfr-object__arrange-order-description">
					{Liferay.Language.get(
						'drag-fields-and-relationships-to-set-their-order'
					)}
				</p>

				<OrderableTable<Row>
					fields={[
						{
							headingTitle: true,
							label: Liferay.Language.get('name'),
							name: 'label',
						},
						{
							label: Liferay.Language.get('type'),
							name: 'type',
						},
						{
							contentRenderer: {component: SourceCell},
							label: Liferay.Language.get('source'),
							name: 'source',
						},
					]}
					getItemId={({id}) => id}
					items={rows}
					lockedItemTitle={Liferay.Language.get(
						'clear-the-search-to-arrange-the-order'
					)}
					movableWhileSearching={false}
					noItemsDescription={Liferay.Language.get(
						'sorry,-no-results-were-found'
					)}
					noItemsTitle={Liferay.Language.get('no-results-found')}
					onOrderChange={() => {}}
				/>
			</div>
		</SidePanelContent>
	);
}

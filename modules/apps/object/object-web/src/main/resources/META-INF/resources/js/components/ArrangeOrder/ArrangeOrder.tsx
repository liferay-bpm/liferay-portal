/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayCheckbox} from '@clayui/form';
import {SidePanelContent} from '@liferay/object-js-components-web';
import {OrderableTable} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import React from 'react';

import {ArrangeOrderRow} from '../../utils/arrangeOrder';
import FDSSourceDataRenderer from '../FDSPropsTransformer/FDSSourceDataRenderer';
import {useArrangeOrder} from './useArrangeOrder';

import './ArrangeOrder.scss';

function SourceCell({item}: {item: ArrangeOrderRow}) {
	return <FDSSourceDataRenderer itemData={item} />;
}

export default function ArrangeOrder({
	metadataObjectFieldNames,
	objectDefinitionExternalReferenceCode,
}: {
	metadataObjectFieldNames: string[];
	objectDefinitionExternalReferenceCode: string;
}) {
	const {
		fixedFieldsCount,
		loading,
		setShowFixedFields,
		showFixedFields,
		visibleRows,
	} = useArrangeOrder({
		metadataObjectFieldNames,
		objectDefinitionExternalReferenceCode,
	});

	if (loading) {
		return null;
	}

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

				<ClayCheckbox
					checked={showFixedFields}
					label={sub(
						Liferay.Language.get('show-fixed-fields-x'),
						fixedFieldsCount
					)}
					onChange={() => setShowFixedFields(!showFixedFields)}
				/>

				<OrderableTable<ArrangeOrderRow>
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
					isItemMovable={({fixed}) => !fixed}
					items={visibleRows}
					lockedItemTitle={Liferay.Language.get(
						'liferay-sets-the-order-of-fixed-fields'
					)}
					movableWhileSearching={false}
					noItemsDescription={Liferay.Language.get(
						'sorry,-no-results-were-found'
					)}
					noItemsTitle={Liferay.Language.get('no-results-found')}
					onOrderChange={() => {}}
					searchLockedItemTitle={Liferay.Language.get(
						'clear-the-search-to-arrange-the-order'
					)}
				/>
			</div>
		</SidePanelContent>
	);
}

/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import ClayModal, {useModal} from '@clayui/modal';
import {API, stringUtils} from '@liferay/object-js-components-web';
import {OrderableTable, openToast} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import React, {useEffect, useMemo, useState} from 'react';

import FDSSourceDataRenderer from '../FDSPropsTransformer/FDSSourceDataRenderer';
import {
	ObjectDefinitionPriorityRow,
	getObjectDefinitionPriorityRows,
} from './objectDefinitionPrioritiesUtil';

function SourceCell({item}: {item: ObjectDefinitionPriorityRow}) {
	return <FDSSourceDataRenderer itemData={item} />;
}

const FIELDS = [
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
];

export function ModalEditObjectDefinitionPriorities({
	objectDefinitionId,
	onClose: onCloseModal,
}: {
	objectDefinitionId: number;
	onClose: () => void;
}) {
	const [objectDefinition, setObjectDefinition] =
		useState<ObjectDefinition | null>(null);
	const {observer, onClose} = useModal({onClose: onCloseModal});

	useEffect(() => {
		let cancelled = false;

		API.getObjectDefinitionById(objectDefinitionId)
			.then((objectDefinition) => {
				if (cancelled) {
					return;
				}

				if (
					!objectDefinition.objectFields ||
					!objectDefinition.objectRelationships
				) {
					throw new Error();
				}

				setObjectDefinition(objectDefinition);
			})
			.catch(() => {
				if (cancelled) {
					return;
				}

				openToast({
					message: Liferay.Language.get(
						'an-unexpected-error-occurred'
					),
					type: 'danger',
				});

				onCloseModal();
			});

		return () => {
			cancelled = true;
		};
	}, [objectDefinitionId, onCloseModal]);

	const rows = useMemo(
		() =>
			objectDefinition
				? getObjectDefinitionPriorityRows(objectDefinition)
				: [],
		[objectDefinition]
	);

	return (
		<ClayModal center observer={observer} size="lg">
			<ClayModal.Header
				closeButtonAriaLabel={Liferay.Language.get('close')}
			>
				{Liferay.Language.get('arrange-fields-and-relationships')}
			</ClayModal.Header>

			<ClayModal.Body>
				{objectDefinition ? (
					<>
						<h4 className="sheet-subtitle">
							{Liferay.Language.get('order')}
						</h4>

						<p className="text-secondary">
							{sub(
								Liferay.Language.get(
									'drag-items-or-use-the-actions-menu-to-set-the-order-of-fields-and-relationships-for-x'
								),
								stringUtils.getLocalizableLabel({
									fallbackLabel: objectDefinition.name,
									fallbackLanguageId:
										objectDefinition.defaultLanguageId,
									labels: objectDefinition.label,
								})
							)}
						</p>

						<OrderableTable<ObjectDefinitionPriorityRow>
							className="border-0 m-0 p-0"
							fields={FIELDS}
							getItemId={({id}) => id}
							isItemMovable={() => false}
							items={rows}
							noItemsDescription={Liferay.Language.get(
								'sorry,-no-results-were-found'
							)}
							noItemsTitle={Liferay.Language.get(
								'no-results-found'
							)}
							onOrderChange={() => {}}
							showSearch={false}
						/>
					</>
				) : (
					<ClayLoadingIndicator />
				)}
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton
							displayType="secondary"
							onClick={() => onClose()}
						>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton disabled>
							{Liferay.Language.get('save')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
}

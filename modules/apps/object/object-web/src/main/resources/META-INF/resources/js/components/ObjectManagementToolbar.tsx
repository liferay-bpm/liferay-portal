/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import {API, ManagementToolbar} from '@liferay/object-js-components-web';
import React, {useCallback, useState} from 'react';

import {ModalEditObjectDefinitionPriorities} from './ObjectDefinitionPriorities/ModalEditObjectDefinitionPriorities';

interface ObjectManagementToolbarProps {
	allowStandaloneObjectEntry: boolean;
	backURL: string;
	hasPublishObjectPermission: boolean;
	hasUpdateObjectDefinitionPermission: boolean;
	isApproved: boolean;
	isRootDescendantNode: boolean;
	isRootNode: boolean;
	label: string;
	loading: boolean;
	objectDefinitionExternalReferenceCode: string;
	objectDefinitionId: number;
	onSubmit: (draft: boolean) => void;
	portletNamespace: string;
	screenNavigationCategoryKey: string;
	system: boolean;
}

export default function ObjectManagementToolbar({
	allowStandaloneObjectEntry,
	backURL,
	hasPublishObjectPermission,
	hasUpdateObjectDefinitionPermission,
	isApproved,
	isRootDescendantNode,
	isRootNode,
	label,
	loading,
	objectDefinitionExternalReferenceCode,
	objectDefinitionId,
	onSubmit,
	portletNamespace,
	screenNavigationCategoryKey,
	system,
}: ObjectManagementToolbarProps) {
	const inheritanceLabel = isRootDescendantNode
		? Liferay.Language.get('inherited')
		: isRootNode
			? Liferay.Language.get('root-object')
			: Liferay.Language.get('standard');

	const [
		showModalEditObjectDefinitionPriorities,
		setShowModalEditObjectDefinitionPriorities,
	] = useState(false);

	const closeModalEditObjectDefinitionPriorities = useCallback(
		() => setShowModalEditObjectDefinitionPriorities(false),
		[]
	);

	const showEditObjectDefinitionPrioritiesButton =
		Liferay.FeatureFlags['LPD-110248'] &&
		hasUpdateObjectDefinitionPermission &&
		(screenNavigationCategoryKey === 'fields' ||
			screenNavigationCategoryKey === 'relationships');

	return (
		<>
			<ManagementToolbar
				backURL={backURL}
				badgeClassName={system ? 'label-info' : 'label-warning'}
				badgeLabel={
					system
						? Liferay.Language.get('system')
						: Liferay.Language.get('custom')
				}
				className="border-bottom"
				enableBoxShadow={false}
				entityId={objectDefinitionId}
				hasPublishPermission={hasPublishObjectPermission}
				hasUpdatePermission={hasUpdateObjectDefinitionPermission}
				helpMessage={Liferay.Language.get(
					'unique-key-for-referencing-the-object-definition'
				)}
				inheritanceClassName={
					isRootDescendantNode || isRootNode
						? 'label-inverse-info'
						: 'label-inverse-secondary'
				}
				inheritanceIconSymbol={
					isRootDescendantNode
						? allowStandaloneObjectEntry
							? 'unlock'
							: 'lock'
						: undefined
				}
				inheritanceLabel={inheritanceLabel}
				inheritanceTitle={
					isRootDescendantNode
						? allowStandaloneObjectEntry
							? Liferay.Language.get(
									'flexible-inheritance-tooltip'
								)
							: Liferay.Language.get('strict-inheritance-tooltip')
						: undefined
				}
				isApproved={isApproved}
				isRootDescendantNode={isRootDescendantNode}
				label={label}
				loading={loading}
				objectDefinitionExternalReferenceCode={
					objectDefinitionExternalReferenceCode
				}
				objectDefinitionExternalReferenceCodeSaveURL={`/o/object-admin/v1.0/object-definitions/${objectDefinitionId}`}
				onGetEntity={() =>
					API.getObjectDefinitionById(objectDefinitionId)
				}
				onSubmit={onSubmit}
				portletNamespace={portletNamespace}
				screenNavigationCategoryKey={screenNavigationCategoryKey}
			>
				{showEditObjectDefinitionPrioritiesButton && (
					<ClayButton
						displayType="secondary"
						onClick={() =>
							setShowModalEditObjectDefinitionPriorities(true)
						}
					>
						<span className="inline-item inline-item-before">
							<ClayIcon symbol="order-list-up" />
						</span>

						{Liferay.Language.get('arrange-order')}
					</ClayButton>
				)}
			</ManagementToolbar>

			{showModalEditObjectDefinitionPriorities && (
				<ModalEditObjectDefinitionPriorities
					objectDefinitionId={objectDefinitionId}
					onClose={closeModalEditObjectDefinitionPriorities}
				/>
			)}
		</>
	);
}

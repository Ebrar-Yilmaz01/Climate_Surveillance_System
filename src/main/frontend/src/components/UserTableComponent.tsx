/**
 * This code is part of the skeleton project provided for students of the course "Software
 * Engineering" offered by Innsbruck University.
 */
import React, { useEffect, useRef, useState } from 'react';

import { Button } from "primereact/button";
import { Card } from 'primereact/card';
import { InputMaskChangeEvent } from "primereact/inputmask";
import { Toast } from 'primereact/toast';
import 'primeicons/primeicons.css';

import UserListComponent from "./UserListComponent";
import UserDialog from "./UserDialog";

import { createUserxRoleArrayFromStrings, UserxValidationResult } from '../utilities/userxUtilities';
import { CheckboxChangeEvent } from "primereact/checkbox";
import { AdminControllerApi, UserxCreateDTO, UserxDTO } from "../generated-skeleton-api";

/**
 * Local form model used inside this component.
 * It keeps the edit/create dialog simple and avoids mixing API DTO types.
 */
type EditableUser = {
    id?: number;
    username: string;
    firstName: string;
    lastName: string;
    email: string;
    phone: string;
    enabled: boolean;
    roles: string[];
    password: string;
};

/**
 * Component for managing users.
 */
const UserTable = () => {
    const [users, setUsers] = useState<UserxDTO[]>([]);
    const [loading, setLoading] = useState<boolean>(true);

    // Only the form model is stored here, not the raw API DTO types.
    const [selectedUser, setSelectedUser] = useState<EditableUser | null>(null);

    const [isNewUser, setIsNewUser] = useState<boolean>(false);
    const [dialogVisible, setDialogVisible] = useState<boolean>(false);
    const [validation, setValidation] = useState<UserxValidationResult>({ valid: true });

    const toast = useRef<Toast | null>(null);

    /**
     * Fetch all users from the backend on mount once.
     */
    useEffect(() => {
        const fetchUsers = async () => {
            try {
                const adminControllerApi = new AdminControllerApi();
                const userxData = await adminControllerApi
                    .getAllUsers({ withCredentials: true })
                    .then(response => response.data);

                setUsers(userxData);
            } catch (err: any) {
                console.error('Error fetching users:', err);
            } finally {
                setLoading(false);
            }
        };

        void fetchUsers();
    }, []);

    /**
     * Validate the user object.
     * @param user
     * @param opts
     */
    const validateUser = (
        user: EditableUser | null,
        opts: { requirePassword?: boolean } = { requirePassword: true }
    ): UserxValidationResult => {
        if (!user) return { valid: false, message: 'No user selected' };

        const required: (keyof Pick<EditableUser, 'firstName' | 'lastName' | 'username'>)[] = [
            'firstName',
            'lastName',
            'username'
        ];

        const { requirePassword = true } = opts;
        const fieldErrors: Partial<Record<keyof EditableUser, string>> = {};

        required.forEach((k) => {
            const v = (user[k] as unknown as string) ?? '';
            if (!v.trim()) fieldErrors[k] = 'Required';
        });

        const pwd = user.password ?? '';
        if (requirePassword && !pwd.trim()) {
            fieldErrors.password = 'Required';
        }

        if (!Array.isArray(user.roles) || user.roles.length === 0) {
            fieldErrors.roles = 'Required';
        }

        const valid = Object.keys(fieldErrors).length === 0;
        return valid
            ? { valid }
            : { valid, message: 'Please fill in all required fields', fieldErrors };
    };

    /**
     * Handle the submit event for the user dialog.
     */
    const handleSubmit = async () => {
        const validationResult = validateUser(selectedUser, { requirePassword: isNewUser });
        if (!validationResult.valid) {
            setValidation(validationResult);
            console.error('Please fill in all required fields.');
            return;
        }

        setValidation({ valid: true });

        if (isNewUser) {
            await createUser();
        } else {
            await updateUser();
        }

        hideDialog();
    };

    /**
     * Create a new user and update the state.
     */
    const createUser = async () => {
        if (!selectedUser) return;

        try {
            const adminControllerAPI = new AdminControllerApi();

            const userToCreate: UserxCreateDTO = {
                username: selectedUser.username,
                firstName: selectedUser.firstName,
                lastName: selectedUser.lastName,
                email: selectedUser.email,
                phone: selectedUser.phone,
                enabled: selectedUser.enabled,
                roles: createUserxRoleArrayFromStrings(selectedUser.roles) as any,
                password: selectedUser.password
            } as UserxCreateDTO;

            const newUser: UserxDTO = await adminControllerAPI
                .createUser({ userxCreateDTO: userToCreate })
                .then(response => response.data);

            setUsers([...users, newUser]);
        } catch (err: any) {
            console.error('Error saving user:', err);
            toast.current?.show({ severity: 'error', summary: 'Error', detail: 'Error saving user', life: 3000 });
        }
    };

    /**
     * Update an existing user and update the state.
     */
    const updateUser = async () => {
        if (!selectedUser) return;
        if (selectedUser.id === undefined) return;

        try {
            const adminControllerAPI = new AdminControllerApi();

            const userToUpdate: UserxDTO = {
                id: selectedUser.id,
                username: selectedUser.username,
                firstName: selectedUser.firstName,
                lastName: selectedUser.lastName,
                email: selectedUser.email,
                phone: selectedUser.phone,
                enabled: selectedUser.enabled,
                roles: new Set(createUserxRoleArrayFromStrings(selectedUser.roles)) as any
            } as UserxDTO;

            const updatedUser = await adminControllerAPI.updateUser({
                userxDTO: userToUpdate,
                id: selectedUser.id
            }).then(response => response.data);

            setUsers(users.map((user: UserxDTO) => user.id === updatedUser.id ? updatedUser : user));
            hideDialog();
        } catch (err: any) {
            console.error('Error updating user:', err);
            toast.current?.show({ severity: 'error', summary: 'Error', detail: 'Error updating user', life: 3000 });
        }
    };

    /**
     * Open the edit dialog for a user.
     * @param user
     */
    const openEditDialog = (user: UserxDTO) => {
        setSelectedUser({
            id: user.id,
            username: user.username ?? '',
            firstName: user.firstName ?? '',
            lastName: user.lastName ?? '',
            email: user.email ?? '',
            phone: user.phone ?? '',
            enabled: user.enabled ?? true,
            roles: Array.from(user.roles ?? []).map(role => String(role)),
            password: ''
        });
        setValidation({ valid: true });
        setIsNewUser(false);
        showDialog();
    };

    /**
     * Open the dialog for creating a new user.
     */
    const openNewUserDialog = () => {
        const newUser: EditableUser = {
            username: '',
            firstName: '',
            lastName: '',
            email: '',
            phone: '',
            enabled: true,
            roles: [],
            password: ''
        };

        setSelectedUser(newUser);
        showDialog();
        setIsNewUser(true);
    };

    /**
     * Show the dialog.
     */
    const showDialog = () => {
        setValidation({ valid: true });
        setDialogVisible(true);
    };

    /**
     * Hide the dialog.
     */
    const hideDialog = () => {
        setValidation({ valid: true });
        setDialogVisible(false);
    };

    /**
     * Handle input changes for the user dialog.
     * @param event
     */
    const handleInputChange = (event: React.ChangeEvent<HTMLInputElement> | InputMaskChangeEvent) => {
        if (!selectedUser) return;

        const { name, value } = event.target;
        setSelectedUser({ ...selectedUser, [name]: value });
    };

    /**
     * Handle user enabled change for the user dialog.
     * @param event
     */
    const handleUserEnabledChange = (event: CheckboxChangeEvent) => {
        if (!selectedUser) return;

        const { name, checked } = event.target;
        setSelectedUser({ ...selectedUser, [name]: checked });
    };

    /**
     * Handle roles change for the user dialog.
     * @param event
     */
    const handleRolesChange = (event: { value: string[] }) => {
        if (!selectedUser) return;

        // Keep form state as string[] and convert only when calling the API.
        setSelectedUser({ ...selectedUser, roles: event.value });
    };

    return (
        <Card title="User List" className="m-4">
            <Toast ref={toast} />

            <Button
                label="Add User"
                icon="pi pi-plus"
                className="p-button-raised p-button-rounded"
                style={{ marginBottom: "10px" }}
                onClick={openNewUserDialog}
            />

            <UserListComponent
                users={users as any}
                loading={loading}
                onEditUser={openEditDialog}
            />
            <UserDialog
                visible={dialogVisible}
                user={selectedUser as any}
                isNewUser={isNewUser}
                validation={validation}
                onHide={hideDialog}
                onSubmit={handleSubmit}
                onInputChange={handleInputChange}
                onRolesChange={handleRolesChange}
                onUserEnabledChange={handleUserEnabledChange}
            />
        </Card>
    );
};

export default UserTable;
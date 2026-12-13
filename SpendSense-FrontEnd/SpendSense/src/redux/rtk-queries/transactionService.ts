import { createApi } from "@reduxjs/toolkit/query/react";
import baseQueryWithReauth from "../config/baseQueryWithReauth";
import { dashboardApi } from "./dashboardService";

export interface TransactionApiResponse {
  success: boolean;
  message: string;
  content: TransactionRow[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export type TransactionRow = {
  id: string; //UUID is a string not number
  amount: number;
  title: string;
  remarks: string;
  recurring: boolean;
  transactionDate: string; //ISO date string
  nextDueDate?: string | null;
  lastUpdated?: string | null;
  catId: number;
  catName: string;
  transactionType: TransactionType;
};

export interface TransactionFilters {
  startDate?: string; //yyyy-mm-dd
  endDate?: string; //yyyy-mm-dd
  min?: number;
  max?: number;
  catId?: number;
  transactionType?: TransactionType;
  isRecurring?: boolean;
  title?: string;

  page?: number;
  size?: number;
  sortField?: string;
  sortDirection?: "ASC" | "DESC";
}

export type Categories = {
  id: number;
  name: string;
  deleted: boolean;
  system: boolean;
  transactionType: TransactionType;
  userName: string;
};

export interface CategoriesResponse<T = Categories[]> {
  success: boolean;
  message: string;
  data: T;
}

export interface NewTransactionResponse {
  success: string;
  message: string;
  data: TransactionRow[]; //reuse transaction row type here as it is the same
}

export interface EditedTransactionResponse {
  success: boolean;
  message: string;
  data: TransactionRow;
}

export interface GetTransactionResponse {
  success: boolean;
  message: string;
  data: TransactionRow;
}

export type EditTransactionRequest = {
  amount?: number;
  title?: string;
  remarks?: string;
  recurring?: boolean;
  date?: string; //format date field to dd-MM-yyyy
  categoryId?: number;
};

export type NewTransactionRequest = {
  amount: number;
  title: string;
  remarks: string;
  recurring: boolean;
  date: string;
  categoryId: number; //cat id
};

export type NewCategoryRequest = {
  name: string;
  transactionType: TransactionType;
};

export type TransactionType = "income" | "expense";

//Call the API
export const transactionApi = createApi({
  reducerPath: "transactionApi",
  baseQuery: baseQueryWithReauth,
  tagTypes: ["Categories", "Transactions"], //If user updates category in app we want the drop down list to update accordingly by refetching
  endpoints: (builder) => ({
    //POST request for all the transactions for logged in User with filters
    searchTransactions: builder.query<
      TransactionApiResponse,
      Partial<TransactionFilters>
    >({
      query: (body) => {
        return {
          url: `/transactions/search`,
          method: "POST",
          body,
        };
      },
      providesTags: ["Transactions"],
    }),

    //Get a single transaction by id
    getTransaction: builder.query<TransactionRow, string>({
      query: (id) => {
        return {
          url: `/transactions/${id}`,
          method: "GET",
        };
      },
      transformResponse: (response: GetTransactionResponse) => response.data,
      providesTags: ["Transactions"],
    }),
    //PATCH request for transaction to be edited
    editTransactions: builder.mutation<
      EditedTransactionResponse,
      { id: string; body: EditTransactionRequest }
    >({
      query: ({ id, body }) => {
        return {
          url: `/transactions/${id}`,
          method: "PATCH",
          body,
        };
      },
      invalidatesTags: ["Transactions"],
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          await queryFulfilled;
          dispatch(dashboardApi.util.invalidateTags(["Dashboard"]));
        } catch {
          // no-op: don't invalidate caches if mutation failed
        }
      },
    }),
    //Single transaction delete
    deleteTransaction: builder.mutation<void, string>({
      query: (id) => {
        return {
          url: `/transactions/${id}`,
          method: "DELETE",
        };
      },
      invalidatesTags: ["Transactions"],
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          await queryFulfilled;
          dispatch(dashboardApi.util.invalidateTags(["Dashboard"]));
        } catch {
          // no-op: don't invalidate caches if mutation failed
        }
      },
    }),
    //Get Request for User categories
    getCategories: builder.query<{ id: number; name: string }[], void>({
      query: () => ({
        url: "/cat/allCategories",
        method: "GET",
      }),
      providesTags: ["Categories"],
      transformResponse: (response: CategoriesResponse) =>
        (response.data || []).map((c) => ({ id: c.id, name: c.name })),
    }),
    //Get Request to get all User Categries with full response
    getCategoriesWithFullRes: builder.query<CategoriesResponse, void>({
      query: () => ({
        url: "/cat/allCategories",
        method: "GET",
      }),
      providesTags: ["Categories"],
    }),
    //POST Request to add a new category
    addNewCat: builder.mutation<CategoriesResponse<Categories>, NewCategoryRequest>({
      query: (body) => {
        return {
          url: "/cat/createCat",
          method: "POST",
          body,
        };
      },
      invalidatesTags: ["Categories"], //So everytime a new cat is passed get api for categories will be fetched again
    }),
    editCategory: builder.mutation<
      CategoriesResponse<Categories>,
      { id: number; body: Partial<NewCategoryRequest> }
    >({
      query: ({ id, body }) => ({ url: `/cat/editCat/${id}`, method: "PATCH", body }),
      invalidatesTags: (_result, error) => error ? [] : ["Categories", "Transactions"],
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          await queryFulfilled;
          dispatch(dashboardApi.util.invalidateTags(["Dashboard"]));
        } catch {
          // Keep the dashboard cache when the edit fails.
        }
      },
    }),
    deleteCategory: builder.mutation<CategoriesResponse<Categories>, number>({
      query: (id) => ({ url: `/cat/deleteCat/${id}`, method: "DELETE" }),
      invalidatesTags: (_result, error) => error ? [] : ["Categories"],
    }),
    //POST Request for User to add new transactions
    addNewTxn: builder.mutation<NewTransactionResponse, NewTransactionRequest>({
      query: (body) => {
        return {
          url: "/transactions/addNewTransaction",
          method: "POST",
          body,
        };
      },
      invalidatesTags: ["Transactions"],
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          await queryFulfilled;
          dispatch(dashboardApi.util.invalidateTags(["Dashboard"]));
        } catch {
          // no-op: don't invalidate caches if mutation failed
        }
      },
    }),
  }),
});

export const {
  useSearchTransactionsQuery,
  useGetTransactionQuery,
  useEditTransactionsMutation,
  useGetCategoriesQuery,
  useGetCategoriesWithFullResQuery,
  useAddNewTxnMutation,
  useAddNewCatMutation,
  useEditCategoryMutation,
  useDeleteCategoryMutation,
  useDeleteTransactionMutation,
} = transactionApi;

export default transactionApi;

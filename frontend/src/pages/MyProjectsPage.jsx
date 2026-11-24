import { useEffect } from "react";
import { useAuthContext } from "../context/AuthContext";
import Heading from "../ui/Heading";
import { MyProjects } from "../features/projects/MyProjects";
import Pagination from "../ui/Pagination";
import { useSearchParams } from "react-router-dom";
import SortingFiltration from "../features/projects/SortingFiltration";
import { TableContainer } from "../ui/TableContainer";
import Panel from "../ui/Panel";
import useMyProjects from "../features/projects/useMyProjects";
import styled from "styled-components";
import CreateProjectButton from "../features/projects/CreateProjectButton";

const HeadingWrapper = styled.div`
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 1.6rem;
`;

function MyProjectsPage() {
  const [searchParams, setSearchParams] = useSearchParams();

  const getParamOrDefault = (param, defaultValue) => {
    return searchParams.get(param) ?? defaultValue;
  };

  const page = Number(getParamOrDefault("page", 1));
  const size = Number(getParamOrDefault("size", 5));
  const sortDirection = getParamOrDefault("sortDirection", "desc");
  const sortBy = getParamOrDefault("sortBy", "createdAt");

  const { logout } = useAuthContext();

  const { projects, totalPages, isError } = useMyProjects({
    page,
    size,
    sortDirection,
    sortBy,
    logout,
  });

  // keep the page in range; only navigate when it actually changes, so the effect cannot loop
  useEffect(() => {
    let validPage = page;
    if (page < 1 || isError) validPage = 1;
    else if (totalPages > 0 && page > totalPages) validPage = totalPages;

    if (validPage !== page) {
      searchParams.set("page", `${validPage}`);
      setSearchParams(searchParams);
    }
  }, [page, totalPages, isError, searchParams, setSearchParams]);

  return (
    <>
      <HeadingWrapper>
        <Heading spacing={2} as="h1">
          My Projects
        </Heading>
        <CreateProjectButton size="medium" />
      </HeadingWrapper>
      <TableContainer>
        <Panel>
          <MyProjects
            pagination={<Pagination pagesTotal={totalPages} />}
            data={projects}
          />
        </Panel>
        <SortingFiltration />
      </TableContainer>
    </>
  );
}

export default MyProjectsPage;

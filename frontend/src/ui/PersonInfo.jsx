/** Name and email of a user, rendered as two lines (used inside table cells). */
function PersonInfo({ person }) {
  return (
    <>
      <p>{`${person.firstName} ${person.lastName} `}</p>
      <p>{`(${person.email})`}</p>
    </>
  );
}

export default PersonInfo;
